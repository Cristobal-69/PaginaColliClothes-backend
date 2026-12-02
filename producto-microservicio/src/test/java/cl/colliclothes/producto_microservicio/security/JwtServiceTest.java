package cl.colliclothes.producto_microservicio.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    static final String SECRETO = "una-clave-de-pruebas-de-mas-de-32-caracteres!!";

    static String token(String secreto, long expiraEnMs, String rol, Long uid) {
        var builder = Jwts.builder()
                .subject("admin@colliclothes.cl")
                .expiration(new Date(System.currentTimeMillis() + expiraEnMs))
                .signWith(Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8)));
        if (rol != null) {
            builder.claim("rol", rol);
        }
        if (uid != null) {
            builder.claim("uid", uid);
        }
        return builder.compact();
    }

    private final JwtService jwt = new JwtService(SECRETO);

    @Test
    void leeCorreoRolEId() {
        AuthUser u = jwt.leer(token(SECRETO, 60_000, "ADMIN", 4L));

        assertEquals("admin@colliclothes.cl", u.correo());
        assertEquals("ADMIN", u.rol());
        assertEquals(4L, u.id());
    }

    @Test
    void sinUidIgualFuncionaYElIdQuedaNulo() {
        AuthUser u = jwt.leer(token(SECRETO, 60_000, "CLIENTE", null));

        assertEquals("CLIENTE", u.rol());
        assertNull(u.id());
    }

    @Test
    void rechazaUnTokenSinRol() {
        assertThrows(JwtException.class, () -> jwt.leer(token(SECRETO, 60_000, null, 1L)));
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() {
        assertThrows(JwtException.class,
                () -> jwt.leer(token("otra-clave-distinta-de-mas-de-32-caracteres!!", 60_000, "ADMIN", 1L)));
    }

    @Test
    void rechazaUnTokenVencido() {
        assertThrows(JwtException.class, () -> jwt.leer(token(SECRETO, -60_000, "ADMIN", 1L)));
    }
}
