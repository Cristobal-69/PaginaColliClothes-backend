package cl.colliclothes.boleta_microservicio;

import cl.colliclothes.boleta_microservicio.client.ProductoClient;
import cl.colliclothes.boleta_microservicio.dto.BoletaRequest;
import cl.colliclothes.boleta_microservicio.dto.ItemPrecio;
import cl.colliclothes.boleta_microservicio.dto.ItemRequest;
import cl.colliclothes.boleta_microservicio.dto.ItemStock;
import cl.colliclothes.boleta_microservicio.model.Boleta;
import cl.colliclothes.boleta_microservicio.model.EstadoBoleta;
import cl.colliclothes.boleta_microservicio.repository.BoletaRepository;
import cl.colliclothes.boleta_microservicio.security.AuthUser;
import cl.colliclothes.boleta_microservicio.service.BoletaService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BoletaServiceTest {

    private static final AuthUser ANA = new AuthUser(7L, "ana@correo.cl", "CLIENTE");

    @Mock
    private BoletaRepository boletaRepository;

    @Mock
    private ProductoClient productoClient;

    @InjectMocks
    private BoletaService boletaService;

    private BoletaRequest pedido(boolean pagoExitoso, ItemRequest... items) {
        return new BoletaRequest("Ana", "Soto", "ana@correo.cl", "Calle 123", null,
                "Metropolitana", "Maipú", null, pagoExitoso, List.of(items));
    }

    @Test
    void pagoExitosoDescuentaStockYArmaElDetalle() {
        List<ItemStock> items = List.of(new ItemStock(1L, 3), new ItemStock(2L, 1));
        when(productoClient.descontarStock(items)).thenReturn(List.of(
                new ItemPrecio(1L, "Polera", 10000, 3),
                new ItemPrecio(2L, "Gorro", 6990, 1)));
        when(boletaRepository.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        Boleta boleta = boletaService.crear(pedido(true, new ItemRequest(1L, 3), new ItemRequest(2L, 1)), ANA);

        assertEquals(36990, boleta.getTotal());
        assertEquals(EstadoBoleta.PAGADA, boleta.getEstado());
        assertEquals(2, boleta.getDetalles().size());
        assertEquals(7L, boleta.getUsuarioId());
        assertEquals("Polera", boleta.getDetalles().get(0).getProductoNombre());
        assertEquals(30000, boleta.getDetalles().get(0).getSubtotal());
        assertEquals("#20260001", boleta.getNumero());
    }

    @Test
    void pagoFallidoSoloConsultaPreciosYNoTocaElStock() {
        List<ItemStock> items = List.of(new ItemStock(1L, 3));
        when(productoClient.consultar(items)).thenReturn(List.of(new ItemPrecio(1L, "Polera", 10000, 3)));
        when(boletaRepository.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        Boleta boleta = boletaService.crear(pedido(false, new ItemRequest(1L, 3)), ANA);

        assertEquals(EstadoBoleta.FALLIDA, boleta.getEstado());
        verify(productoClient, never()).descontarStock(any());
    }

    @Test
    void siProductoRechazaElStockNoSeGuardaNingunaBoleta() {
        List<ItemStock> items = List.of(new ItemStock(1L, 99));
        when(productoClient.descontarStock(items))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> boletaService.crear(pedido(true, new ItemRequest(1L, 99)), ANA));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(boletaRepository, never()).save(any());
    }

    @Test
    void siFallaElGuardadoSeReponeElStock() {
        List<ItemStock> items = List.of(new ItemStock(1L, 3));
        when(productoClient.descontarStock(items)).thenReturn(List.of(new ItemPrecio(1L, "Polera", 10000, 3)));
        when(boletaRepository.save(any(Boleta.class))).thenThrow(new RuntimeException("BD caída"));

        assertThrows(RuntimeException.class,
                () -> boletaService.crear(pedido(true, new ItemRequest(1L, 3)), ANA));

        verify(productoClient).reponerStock(items);
    }
}
