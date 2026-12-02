package cl.colliclothes.producto_microservicio.controller;

import cl.colliclothes.producto_microservicio.config.GlobalExceptionHandler;
import cl.colliclothes.producto_microservicio.dto.ProductoResponse;
import cl.colliclothes.producto_microservicio.service.ProductoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba el controlador y el manejo de errores sin levantar Spring (no depende de MySQL ni de las
 * anotaciones de test de Spring Boot). Los permisos por rol se prueban en JwtFilterTest y en el Swagger.
 */
class ProductoControllerTest {

    private static final String BODY_VALIDO = """
            {"nombre":"Polera Test","descripcion":"d","categoriaId":1,"precio":9990,
             "oferta":false,"precioOferta":0,"stock":10,"stockCritico":5,"talla":"M","img":"/img/x.jpg"}""";

    private ProductoService productoService;
    private MockMvc mvc;

    private ProductoResponse respuesta() {
        return new ProductoResponse(1L, "Polera Test", "d", 1L, "Poleras", 9990, false, 0, 10, 5, "M", "/img/x.jpg");
    }

    @BeforeEach
    void preparar() {
        productoService = mock(ProductoService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ProductoController(productoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void listarDevuelveLosProductos() throws Exception {
        when(productoService.listar(null)).thenReturn(List.of(respuesta()));

        mvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Polera Test"))
                .andExpect(jsonPath("$[0].categoriaNombre").value("Poleras"));
    }

    @Test
    void listarConFiltroDeCategoria() throws Exception {
        when(productoService.listar(2L)).thenReturn(List.of());

        mvc.perform(get("/api/v1/productos").param("categoriaId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void detalleDevuelveElProducto() throws Exception {
        when(productoService.obtener(1L)).thenReturn(respuesta());

        mvc.perform(get("/api/v1/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void detalleInexistenteDevuelve404ConMensaje() throws Exception {
        when(productoService.obtener(5L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado."));

        mvc.perform(get("/api/v1/productos/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Producto no encontrado."));
    }

    @Test
    void idNoNumericoDevuelve400() throws Exception {
        mvc.perform(get("/api/v1/productos/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crearConDatosValidosDevuelve201() throws Exception {
        when(productoService.crear(any())).thenReturn(respuesta());

        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void crearConDatosInvalidosDevuelve400ConDetalleDeCampos() throws Exception {
        String invalido = """
                {"nombre":"","categoriaId":null,"precio":0,"stock":-1}""";

        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.categoriaId").exists())
                .andExpect(jsonPath("$.errores.precio").exists())
                .andExpect(jsonPath("$.errores.stock").exists());
        verifyNoInteractions(productoService);
    }

    @Test
    void crearConJsonRotoDevuelve400() throws Exception {
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content("{no es json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void actualizarDevuelve200() throws Exception {
        when(productoService.actualizar(any(), any())).thenReturn(respuesta());

        mvc.perform(put("/api/v1/productos/1").contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isOk());
    }

    @Test
    void eliminarDevuelve204() throws Exception {
        mvc.perform(delete("/api/v1/productos/1"))
                .andExpect(status().isNoContent());
        verify(productoService).eliminar(1L);
    }

    @Test
    void ofertasDevuelveLaLista() throws Exception {
        when(productoService.ofertas()).thenReturn(List.of(respuesta()));

        mvc.perform(get("/api/v1/productos/ofertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void criticosDevuelveLaLista() throws Exception {
        when(productoService.criticos()).thenReturn(List.of(respuesta()));

        mvc.perform(get("/api/v1/productos/criticos"))
                .andExpect(status().isOk());
    }
}
