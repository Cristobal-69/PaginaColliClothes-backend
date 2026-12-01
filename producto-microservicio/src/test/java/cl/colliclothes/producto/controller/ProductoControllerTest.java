package cl.colliclothes.producto.controller;

import cl.colliclothes.producto.dto.ProductoResponse;
import cl.colliclothes.producto.security.JwtService;
import cl.colliclothes.producto.security.SecurityConfig;
import cl.colliclothes.producto.service.ProductoService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductoController.class)
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
        "jwt.secret=" + ProductoControllerTest.SECRETO,
        "cors.origen-permitido=http://localhost:3000"
})
class ProductoControllerTest {

    static final String SECRETO = "una-clave-de-pruebas-de-mas-de-32-caracteres!!";

    private static final String BODY_VALIDO = """
            {"nombre":"Polera Test","descripcion":"d","categoriaId":1,"precio":9990,
             "oferta":false,"precioOferta":0,"stock":10,"stockCritico":5,"talla":"M","img":"/img/x.jpg"}""";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private ProductoService productoService;

    private String bearer(String rol) {
        String token = Jwts.builder()
                .subject(rol.toLowerCase() + "@colliclothes.cl")
                .claim("rol", rol)
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)))
                .compact();
        return "Bearer " + token;
    }

    private ProductoResponse respuesta() {
        return new ProductoResponse(1L, "Polera Test", "d", 1L, "Poleras", 9990, false, 0, 10, 5, "M", "/img/x.jpg");
    }

    @Test
    void listarEsPublico() throws Exception {
        when(productoService.listar(null)).thenReturn(List.of(respuesta()));

        mvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Polera Test"))
                .andExpect(jsonPath("$[0].categoriaNombre").value("Poleras"))
                .andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print())
                .andExpect(status().isOk());
    }

    @Test
    void detalleEsPublico() throws Exception {
        when(productoService.obtener(1L)).thenReturn(respuesta());

        mvc.perform(get("/api/v1/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void idNoNumericoDevuelve400() throws Exception {
        mvc.perform(get("/api/v1/productos/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crearSinTokenDevuelve401() throws Exception {
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(productoService);
    }

    @Test
    void crearConTokenInvalidoDevuelve401() throws Exception {
        mvc.perform(post("/api/v1/productos").header("Authorization", "Bearer basura")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearComoClienteDevuelve403() throws Exception {
        mvc.perform(post("/api/v1/productos").header("Authorization", bearer("CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isForbidden());
        verifyNoInteractions(productoService);
    }

    @Test
    void crearComoVendedorDevuelve403() throws Exception {
        mvc.perform(post("/api/v1/productos").header("Authorization", bearer("VENDEDOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isForbidden());
    }

    @Test
    void crearComoAdminDevuelve201() throws Exception {
        when(productoService.crear(any())).thenReturn(respuesta());

        mvc.perform(post("/api/v1/productos").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void crearConDatosInvalidosDevuelve400ConDetalle() throws Exception {
        String invalido = """
                {"nombre":"","categoriaId":null,"precio":0,"stock":-1}""";

        mvc.perform(post("/api/v1/productos").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.categoriaId").exists())
                .andExpect(jsonPath("$.errores.precio").exists())
                .andExpect(jsonPath("$.errores.stock").exists());
        verifyNoInteractions(productoService);
    }

    @Test
    void actualizarComoAdminDevuelve200() throws Exception {
        when(productoService.actualizar(any(), any())).thenReturn(respuesta());

        mvc.perform(put("/api/v1/productos/1").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isOk());
    }

    @Test
    void eliminarComoAdminDevuelve204() throws Exception {
        mvc.perform(delete("/api/v1/productos/1").header("Authorization", bearer("ADMIN")))
                .andExpect(status().isNoContent());
        verify(productoService).eliminar(1L);
    }

    @Test
    void eliminarComoClienteDevuelve403() throws Exception {
        mvc.perform(delete("/api/v1/productos/1").header("Authorization", bearer("CLIENTE")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(productoService);
    }

    @Test
    void criticosSoloAdmin() throws Exception {
        when(productoService.criticos()).thenReturn(List.of(respuesta()));

        mvc.perform(get("/api/v1/productos/criticos"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/productos/criticos").header("Authorization", bearer("VENDEDOR")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/productos/criticos").header("Authorization", bearer("ADMIN")))
                .andExpect(status().isOk());
    }
}
