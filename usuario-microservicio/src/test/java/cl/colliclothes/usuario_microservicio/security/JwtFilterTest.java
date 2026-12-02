package cl.colliclothes.usuario_microservicio.security;

import cl.colliclothes.usuario_microservicio.model.Rol;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.repository.UsuarioRepository;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtFilterTest {

    private static final String SECRETO = "clave-de-prueba-con-mas-de-32-caracteres-1234";

    @Mock
    private UsuarioRepository usuarioRepository;

    private final JwtService jwtService = new JwtService(SECRETO, 60_000);

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private Usuario usuario(Rol rol) {
        Usuario u = new Usuario();
        u.setId(3L);
        u.setCorreo("cliente@correo.cl");
        u.setRol(rol);
        return u;
    }

    private Authentication pasar(String authorization) throws ServletException, IOException {
        JwtFilter filtro = new JwtFilter(jwtService, usuarioRepository);
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/usuarios");
        if (authorization != null) {
            req.addHeader("Authorization", authorization);
        }
        MockFilterChain cadena = new MockFilterChain();
        filtro.doFilter(req, new MockHttpServletResponse(), cadena);
        assertNotNull(cadena.getRequest(), "la petición debe seguir su camino");
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    void tokenValidoAutenticaConElRolActualDeLaBd() throws Exception {
        // el token se emitió cuando era CLIENTE, pero hoy en la BD es ADMIN: manda la BD
        String token = jwtService.generar(usuario(Rol.CLIENTE));
        when(usuarioRepository.findByCorreoIgnoreCase("cliente@correo.cl")).thenReturn(Optional.of(usuario(Rol.ADMIN)));

        Authentication auth = pasar("Bearer " + token);

        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        assertInstanceOf(Usuario.class, auth.getPrincipal());
    }

    @Test
    void tokenValidoDeUsuarioEliminadoNoAutentica() throws Exception {
        String token = jwtService.generar(usuario(Rol.CLIENTE));
        when(usuarioRepository.findByCorreoIgnoreCase("cliente@correo.cl")).thenReturn(Optional.empty());

        assertNull(pasar("Bearer " + token));
    }

    @Test
    void sinHeaderNoAutentica() throws Exception {
        assertNull(pasar(null));
    }

    @Test
    void tokenBasuraNoAutenticaPeroLaPeticionSigue() throws Exception {
        assertNull(pasar("Bearer basura"));
    }

    @Test
    void tokenVencidoNoAutentica() throws Exception {
        String vencido = new JwtService(SECRETO, -1_000).generar(usuario(Rol.ADMIN));

        assertNull(pasar("Bearer " + vencido));
    }
}
