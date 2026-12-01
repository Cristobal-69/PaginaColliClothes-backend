package cl.colliclothes.producto.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRETO = "una-clave-de-pruebas-de-mas-de-32-caracteres!!";

    private String token(String secreto, long expiraEnMs) {
        return Jwts.builder()
                .subject("admin@colliclothes.cl")
                .claim("rol", "ADMIN")
                .expiration(new Date(System.currentTimeMillis() + expiraEnMs))
                .signWith(Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Test
    void leeUnTokenValidoConSuRol() {
        JwtService jwt = new JwtService(SECRETO);

        var claims = jwt.leer(token(SECRETO, 60_000));

        assertEquals("admin@colliclothes.cl", claims.getSubject());
        assertEquals("ADMIN", claims.get("rol", String.class));
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() {
        JwtService jwt = new JwtService(SECRETO);

        assertThrows(JwtException.class,
                () -> jwt.leer(token("otra-clave-distinta-de-mas-de-32-caracteres!!", 60_000)));
    }

    @Test
    void rechazaUnTokenVencido() {
        JwtService jwt = new JwtService(SECRETO);

        assertThrows(JwtException.class, () -> jwt.leer(token(SECRETO, -60_000)));
    }
}
