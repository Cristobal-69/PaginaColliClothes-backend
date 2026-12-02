package cl.colliclothes.usuario_microservicio.controller;

import cl.colliclothes.usuario_microservicio.config.GlobalExceptionHandler;
import cl.colliclothes.usuario_microservicio.dto.AuthResponse;
import cl.colliclothes.usuario_microservicio.dto.RegistroRequest;
import cl.colliclothes.usuario_microservicio.model.Rol;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.service.AuthService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba el controlador y el manejo de errores sin levantar Spring ni MySQL.
 * Las reglas de permisos por rol se prueban en JwtFilterTest y en SecurityConfig (ver README).
 */
class AuthControllerTest {

    private AuthService authService;
    private MockMvc mvc;

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(3L);
        u.setNombre("Cliente");
        u.setApellido("Demo");
        u.setCorreo("cliente@correo.cl");
        u.setClave("hash-bcrypt");
        u.setRol(Rol.CLIENTE);
        return u;
    }

    @BeforeEach
    void preparar() {
        authService = mock(AuthService.class);
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarComo(Usuario u) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(u, null, List.of()));
    }

    @Test
    void loginDevuelveElTokenYElRol() throws Exception {
        when(authService.login(any())).thenReturn(
                new AuthResponse("el-token", 1L, "Admin", "Colli", "admin@colliclothes.cl", Rol.ADMIN));

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@colliclothes.cl\",\"clave\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("el-token"))
                .andExpect(jsonPath("$.rol").value("ADMIN"));
    }

    @Test
    void loginConCredencialesMalasDevuelve401ConMensaje() throws Exception {
        when(authService.login(any())).thenThrow(
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos."));

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@colliclothes.cl\",\"clave\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos."));
    }

    @Test
    void loginConCamposInvalidosDevuelve400ConDetalle() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"abc\",\"clave\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.clave").exists());
        verifyNoInteractions(authService);
    }

    @Test
    void registroDevuelve201() throws Exception {
        when(authService.registrar(any(RegistroRequest.class))).thenReturn(
                new AuthResponse("el-token", 9L, "Ana", "Soto", "ana@correo.cl", Rol.CLIENTE));

        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"apellido\":\"Soto\",\"correo\":\"ana@correo.cl\",\"clave\":\"secreta123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("CLIENTE"));
    }

    @Test
    void registroConClaveCortaDevuelve400() throws Exception {
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"apellido\":\"Soto\",\"correo\":\"ana@correo.cl\",\"clave\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.clave").exists());
    }

    @Test
    void registroConCorreoRepetidoDevuelve409() throws Exception {
        when(authService.registrar(any())).thenThrow(
                new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo."));

        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"apellido\":\"Soto\",\"correo\":\"ana@correo.cl\",\"clave\":\"secreta123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void renovarEntregaTokenNuevoAlUsuarioAutenticado() throws Exception {
        Usuario u = usuario();
        autenticarComo(u);
        when(authService.renovar(u)).thenReturn(new AuthResponse("nuevo", 3L, "Cliente", "Demo", "cliente@correo.cl", Rol.CLIENTE));

        mvc.perform(post("/api/v1/auth/renovar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("nuevo"));
        verify(authService).renovar(u);
    }

    @Test
    void meDevuelveLosDatosSinLaClave() throws Exception {
        autenticarComo(usuario());

        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("cliente@correo.cl"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.clave").doesNotExist());
    }
}
