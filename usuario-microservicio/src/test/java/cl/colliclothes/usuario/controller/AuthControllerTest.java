package cl.colliclothes.usuario.controller;

import cl.colliclothes.usuario.dto.AuthResponse;
import cl.colliclothes.usuario.model.Rol;
import cl.colliclothes.usuario.model.Usuario;
import cl.colliclothes.usuario.repository.UsuarioRepository;
import cl.colliclothes.usuario.security.JwtService;
import cl.colliclothes.usuario.security.SecurityConfig;
import cl.colliclothes.usuario.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
        "jwt.secret=una-clave-de-pruebas-de-mas-de-32-caracteres!!",
        "jwt.expiration-ms=60000",
        "cors.origen-permitido=http://localhost:3000"
})
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private AuthService authService;

    @MockBean
    private UsuarioRepository usuarioRepository;

    @Test
    void loginEsPublicoYDevuelveToken() throws Exception {
        when(authService.login(any())).thenReturn(
                new AuthResponse("el-token", 1L, "Admin", "Colli", "admin@colliclothes.cl", Rol.ADMIN));

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@colliclothes.cl\",\"clave\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("el-token"))
                .andExpect(jsonPath("$.rol").value("ADMIN"));
    }

    @Test
    void loginConCorreoInvalidoDevuelve400() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"abc\",\"clave\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.clave").exists());
        verifyNoInteractions(authService);
    }

    @Test
    void registroEsPublicoYDevuelve201() throws Exception {
        when(authService.registrar(any())).thenReturn(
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
    void renovarSinTokenDevuelve401() throws Exception {
        mvc.perform(post("/api/v1/auth/renovar")).andExpect(status().isUnauthorized());
    }

    @Test
    void meDevuelveLosDatosDelDuenioDelToken() throws Exception {
        Usuario u = new Usuario();
        u.setId(3L);
        u.setNombre("Cliente");
        u.setApellido("Demo");
        u.setCorreo("cliente@correo.cl");
        u.setClave("hash");
        u.setRol(Rol.CLIENTE);
        when(usuarioRepository.findByCorreoIgnoreCase("cliente@correo.cl")).thenReturn(Optional.of(u));

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + jwtService.generar(u)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("cliente@correo.cl"))
                .andExpect(jsonPath("$.clave").doesNotExist());
    }
}
