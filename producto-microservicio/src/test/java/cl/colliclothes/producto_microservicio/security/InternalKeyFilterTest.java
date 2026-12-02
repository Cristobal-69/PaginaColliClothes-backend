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

import static org.junit.jupiter.api.Assertions.*;

class InternalKeyFilterTest {

    private final InternalKeyFilter filtro = new InternalKeyFilter("clave-de-prueba");

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private Authentication pasar(String ruta, String clave) throws ServletException, IOException {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", ruta);
        if (clave != null) {
            req.addHeader("X-Internal-Key", clave);
        }
        MockFilterChain cadena = new MockFilterChain();
        filtro.doFilter(req, new MockHttpServletResponse(), cadena);
        assertNotNull(cadena.getRequest(), "la petición debe seguir su camino");
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    void claveCorrectaEnRutaInternaDaElRolInternal() throws Exception {
        Authentication auth = pasar("/internal/stock/descontar", "clave-de-prueba");

        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_INTERNAL")));
    }

    @Test
    void claveIncorrectaNoAutentica() throws Exception {
        assertNull(pasar("/internal/stock/descontar", "otra-clave"));
    }

    @Test
    void sinHeaderNoAutentica() throws Exception {
        assertNull(pasar("/internal/stock/descontar", null));
    }

    @Test
    void fueraDeInternalNoSeConsideraLaClave() throws Exception {
        assertNull(pasar("/api/v1/productos", "clave-de-prueba"));
    }
}
