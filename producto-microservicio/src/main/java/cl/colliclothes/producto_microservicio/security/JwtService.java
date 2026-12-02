package cl.colliclothes.producto_microservicio.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/** Solo valida tokens: los emite usuario-service con la misma clave secreta. */
@Service
public class JwtService {

    private final SecretKey key;

    public JwtService(@Value("${jwt.secret}") String secreto) {
        this.key = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    /** Lanza una excepción si la firma no calza, el token expiró o no trae rol. */
    public AuthUser leer(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        String rol = claims.get("rol", String.class);
        if (rol == null || rol.isBlank()) {
            throw new JwtException("El token no trae rol.");
        }
        Object uid = claims.get("uid");
        Long id = uid instanceof Number numero ? numero.longValue() : null;
        return new AuthUser(id, claims.getSubject(), rol);
    }
}
