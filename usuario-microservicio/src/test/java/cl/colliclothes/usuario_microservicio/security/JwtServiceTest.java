package cl.colliclothes.usuario_microservicio.security;

import cl.colliclothes.usuario_microservicio.model.Rol;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRETO = "clave-de-prueba-con-mas-de-32-caracteres-1234";

    private Usuario vendedor() {
        Usuario u = new Usuario();
        u.setId(7L);
        u.setCorreo("vendedor@colliclothes.cl");
        u.setRol(Rol.VENDEDOR);
        return u;
    }

    @Test
    void elTokenGuardaElCorreoYElRol() {
        JwtService jwt = new JwtService(SECRETO, 60_000);

        String token = jwt.generar(vendedor());
        Claims claims = jwt.leer(token);

        assertEquals("vendedor@colliclothes.cl", claims.getSubject());
        assertEquals("VENDEDOR", claims.get("rol", String.class));
        // boleta-service lee este claim para saber de quién es cada boleta
        assertEquals(7L, ((Number) claims.get("uid")).longValue());
        assertTrue(jwt.esValido(token));
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() {
        JwtService ajeno = new JwtService("otra-clave-distinta-de-mas-de-32-caracteres-99", 60_000);
        JwtService jwt = new JwtService(SECRETO, 60_000);

        assertFalse(jwt.esValido(ajeno.generar(vendedor())));
    }

    @Test
    void rechazaUnTokenVencido() {
        JwtService jwt = new JwtService(SECRETO, -1_000);

        assertFalse(jwt.esValido(jwt.generar(vendedor())));
    }

    @Test
    void rechazaTextoQueNoEsUnToken() {
        assertFalse(new JwtService(SECRETO, 60_000).esValido("basura"));
    }
}
