package cl.colliclothes.producto_microservicio.security;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;

import static cl.colliclothes.producto_microservicio.security.JwtServiceTest.SECRETO;
import static cl.colliclothes.producto_microservicio.security.JwtServiceTest.token;
import static org.junit.jupiter.api.Assertions.*;

class JwtFilterTest {

    private final JwtFilter filtro = new JwtFilter(new JwtService(SECRETO));

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private Authentication pasar(String authorization) throws ServletException, IOException {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/productos");
        if (authorization != null) {
            req.addHeader("Authorization", authorization);
        }
        MockFilterChain cadena = new MockFilterChain();
        filtro.doFilter(req, new MockHttpServletResponse(), cadena);
        assertNotNull(cadena.getRequest(), "la petición debe seguir su camino");
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    void tokenValidoAutenticaConSuRol() throws Exception {
        Authentication auth = pasar("Bearer " + token(SECRETO, 60_000, "VENDEDOR", 2L));

        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR")));
        assertEquals("admin@colliclothes.cl", ((AuthUser) auth.getPrincipal()).correo());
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
        assertNull(pasar("Bearer " + token(SECRETO, -60_000, "ADMIN", 1L)));
    }

    @Test
    void tokenSinRolNoAutentica() throws Exception {
        assertNull(pasar("Bearer " + token(SECRETO, 60_000, null, 1L)));
    }
}
