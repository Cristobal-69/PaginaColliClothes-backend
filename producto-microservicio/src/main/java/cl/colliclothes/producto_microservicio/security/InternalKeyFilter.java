package cl.colliclothes.producto_microservicio.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/** Autentica las llamadas entre microservicios a /internal/** mediante el header X-Internal-Key. */
@Component
public class InternalKeyFilter extends OncePerRequestFilter {

    private final byte[] claveInterna;

    public InternalKeyFilter(@Value("${internal.key}") String claveInterna) {
        this.claveInterna = claveInterna.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String enviada = request.getHeader("X-Internal-Key");

        // comparación en tiempo constante para no filtrar la clave por diferencias de tiempo
        if (enviada != null && MessageDigest.isEqual(claveInterna, enviada.getBytes(StandardCharsets.UTF_8))) {
            var autoridad = new SimpleGrantedAuthority("ROLE_INTERNAL");
            var auth = new UsernamePasswordAuthenticationToken("servicio-interno", null, List.of(autoridad));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        chain.doFilter(request, response);
    }
}
