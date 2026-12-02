package cl.colliclothes.usuario_microservicio.controller;

import cl.colliclothes.usuario_microservicio.config.GlobalExceptionHandler;
import cl.colliclothes.usuario_microservicio.dto.UsuarioResponse;
import cl.colliclothes.usuario_microservicio.model.Rol;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.service.UsuarioService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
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

class UsuarioControllerTest {

    private static final String BODY_VALIDO = """
            {"nombre":"Vera","apellido":"Vendedora","correo":"vera@colliclothes.cl","clave":"vendedor123","rol":"VENDEDOR"}""";

    private UsuarioService usuarioService;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        usuarioService = mock(UsuarioService.class);
        mvc = MockMvcBuilders.standaloneSetup(new UsuarioController(usuarioService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();

        Usuario admin = new Usuario();
        admin.setId(1L);
        admin.setCorreo("admin@colliclothes.cl");
        admin.setRol(Rol.ADMIN);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(admin, null, List.of()));
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listarNoExponeLaClave() throws Exception {
        when(usuarioService.listar()).thenReturn(
                List.of(new UsuarioResponse(1L, "Admin", "Colli", "admin@colliclothes.cl", Rol.ADMIN)));

        mvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].correo").value("admin@colliclothes.cl"))
                .andExpect(jsonPath("$[0].clave").doesNotExist());
    }

    @Test
    void detalleInexistenteDevuelve404() throws Exception {
        when(usuarioService.obtener(9L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));

        mvc.perform(get("/api/v1/usuarios/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Usuario no encontrado."));
    }

    @Test
    void crearDevuelve201() throws Exception {
        when(usuarioService.crear(any())).thenReturn(
                new UsuarioResponse(5L, "Vera", "Vendedora", "vera@colliclothes.cl", Rol.VENDEDOR));

        mvc.perform(post("/api/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("VENDEDOR"));
    }

    @Test
    void crearConDatosInvalidosDevuelve400() throws Exception {
        String invalido = """
                {"nombre":"","apellido":"x","correo":"no-es-correo","clave":"123"}""";

        mvc.perform(post("/api/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.clave").exists());
        verifyNoInteractions(usuarioService);
    }

    @Test
    void crearConRolInexistenteDevuelve400() throws Exception {
        String rolMalo = """
                {"nombre":"A","apellido":"B","correo":"a@b.cl","clave":"secreta123","rol":"SUPERUSUARIO"}""";

        mvc.perform(post("/api/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(rolMalo))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(usuarioService);
    }

    @Test
    void actualizarDevuelve200() throws Exception {
        when(usuarioService.actualizar(any(), any())).thenReturn(
                new UsuarioResponse(5L, "Vera", "Vendedora", "vera@colliclothes.cl", Rol.VENDEDOR));

        mvc.perform(put("/api/v1/usuarios/5").contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isOk());
    }

    @Test
    void eliminarPasaElIdDelAdminQueHaceLaPeticion() throws Exception {
        mvc.perform(delete("/api/v1/usuarios/7"))
                .andExpect(status().isNoContent());

        verify(usuarioService).eliminar(7L, 1L);
    }

    @Test
    void eliminarLaPropiaCuentaDevuelve409() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "No puedes eliminar tu propia cuenta."))
                .when(usuarioService).eliminar(1L, 1L);

        mvc.perform(delete("/api/v1/usuarios/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No puedes eliminar tu propia cuenta."));
    }
}
