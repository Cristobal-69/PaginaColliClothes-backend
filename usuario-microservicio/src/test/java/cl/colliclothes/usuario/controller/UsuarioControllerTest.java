package cl.colliclothes.usuario.controller;

import cl.colliclothes.usuario.dto.UsuarioResponse;
import cl.colliclothes.usuario.model.Rol;
import cl.colliclothes.usuario.model.Usuario;
import cl.colliclothes.usuario.repository.UsuarioRepository;
import cl.colliclothes.usuario.security.JwtService;
import cl.colliclothes.usuario.security.SecurityConfig;
import cl.colliclothes.usuario.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
        "jwt.secret=una-clave-de-pruebas-de-mas-de-32-caracteres!!",
        "jwt.expiration-ms=60000",
        "cors.origen-permitido=http://localhost:3000"
})
class UsuarioControllerTest {

    private static final String BODY_VALIDO = """
            {"nombre":"Vera","apellido":"Vendedora","correo":"vera@colliclothes.cl","clave":"vendedor123","rol":"VENDEDOR"}""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private UsuarioService usuarioService;

    @MockBean
    private UsuarioRepository usuarioRepository;

    private Usuario admin;

    private Usuario usuario(long id, String correo, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("N");
        u.setApellido("A");
        u.setCorreo(correo);
        u.setClave("hash");
        u.setRol(rol);
        return u;
    }

    /** Registra el usuario en el repositorio simulado y devuelve su header Authorization. */
    private String bearer(Usuario u) {
        when(usuarioRepository.findByCorreoIgnoreCase(u.getCorreo())).thenReturn(Optional.of(u));
        return "Bearer " + jwtService.generar(u);
    }

    @BeforeEach
    void preparar() {
        admin = usuario(1L, "admin@colliclothes.cl", Rol.ADMIN);
    }

    @Test
    void listarSinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/v1/usuarios")).andExpect(status().isUnauthorized());
        verifyNoInteractions(usuarioService);
    }

    @Test
    void listarComoClienteDevuelve403() throws Exception {
        String token = bearer(usuario(3L, "cliente@correo.cl", Rol.CLIENTE));

        mvc.perform(get("/api/v1/usuarios").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void listarComoVendedorDevuelve403() throws Exception {
        String token = bearer(usuario(2L, "vendedor@colliclothes.cl", Rol.VENDEDOR));

        mvc.perform(get("/api/v1/usuarios").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void listarComoAdminNoExponeLaClave() throws Exception {
        when(usuarioService.listar()).thenReturn(List.of(new UsuarioResponse(1L, "Admin", "Colli", "admin@colliclothes.cl", Rol.ADMIN)));

        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].correo").value("admin@colliclothes.cl"))
                .andExpect(jsonPath("$[0].clave").doesNotExist());
    }

    @Test
    void crearComoAdminDevuelve201() throws Exception {
        when(usuarioService.crear(any())).thenReturn(new UsuarioResponse(5L, "Vera", "Vendedora", "vera@colliclothes.cl", Rol.VENDEDOR));

        mvc.perform(post("/api/v1/usuarios").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("VENDEDOR"));
    }

    @Test
    void crearConDatosInvalidosDevuelve400() throws Exception {
        String invalido = """
                {"nombre":"","apellido":"x","correo":"no-es-correo","clave":"123"}""";

        mvc.perform(post("/api/v1/usuarios").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.clave").exists());
        verifyNoInteractions(usuarioService);
    }

    @Test
    void eliminarPasaElIdDelAdminQueHaceLaPeticion() throws Exception {
        mvc.perform(delete("/api/v1/usuarios/7").header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());

        verify(usuarioService).eliminar(7L, 1L);
    }
}
