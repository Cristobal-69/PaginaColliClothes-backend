package cl.colliclothes.producto_microservicio.controller;

import cl.colliclothes.producto_microservicio.config.GlobalExceptionHandler;
import cl.colliclothes.producto_microservicio.dto.ItemPrecio;
import cl.colliclothes.producto_microservicio.dto.ItemStock;
import cl.colliclothes.producto_microservicio.service.StockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifica el contrato JSON que espera el ProductoClient de boleta-service. */
class InternalStockControllerTest {

    private static final String BODY = "[{\"productoId\":1,\"cantidad\":3},{\"productoId\":2,\"cantidad\":1}]";

    private StockService stockService;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        stockService = mock(StockService.class);
        mvc = MockMvcBuilders.standaloneSetup(new InternalStockController(stockService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void descontarRecibeLaListaYDevuelveLosPrecios() throws Exception {
        List<ItemStock> esperado = List.of(new ItemStock(1L, 3), new ItemStock(2L, 1));
        when(stockService.descontar(esperado)).thenReturn(List.of(
                new ItemPrecio(1L, "Polera", 10000, 3),
                new ItemPrecio(2L, "Gorro", 6990, 1)));

        mvc.perform(post("/internal/stock/descontar").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productoId").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Polera"))
                .andExpect(jsonPath("$[0].precioUnitario").value(10000))
                .andExpect(jsonPath("$[0].cantidad").value(3))
                .andExpect(jsonPath("$[1].nombre").value("Gorro"));
    }

    @Test
    void consultarDevuelveLosPrecios() throws Exception {
        when(stockService.consultar(List.of(new ItemStock(1L, 3), new ItemStock(2L, 1))))
                .thenReturn(List.of(new ItemPrecio(1L, "Polera", 10000, 3)));

        mvc.perform(post("/internal/stock/consultar").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].precioUnitario").value(10000));
    }

    @Test
    void reponerDevuelve204SinCuerpo() throws Exception {
        mvc.perform(post("/internal/stock/reponer").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNoContent());

        verify(stockService).reponer(List.of(new ItemStock(1L, 3), new ItemStock(2L, 1)));
    }

    @Test
    void stockInsuficienteLlegaComo409ConElMensajeEnMessage() throws Exception {
        // boleta-service lee el campo "message" para mostrárselo al cliente
        when(stockService.descontar(List.of(new ItemStock(1L, 3), new ItemStock(2L, 1))))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente para Gorro. Disponible: 0."));

        mvc.perform(post("/internal/stock/descontar").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Stock insuficiente para Gorro. Disponible: 0."));
    }
}
