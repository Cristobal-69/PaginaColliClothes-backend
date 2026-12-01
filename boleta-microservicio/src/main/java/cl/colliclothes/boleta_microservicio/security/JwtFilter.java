package cl.colliclothes.boleta_microservicio.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            try {
                AuthUser usuario = jwtService.leer(header.substring(7));
                var autoridad = new SimpleGrantedAuthority("ROLE_" + usuario.rol());
                var auth = new UsernamePasswordAuthenticationToken(usuario, null, List.of(autoridad));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (RuntimeException e) {
                // firma inválida, token vencido o claims incompletos: sigue sin autenticar y responde 401
            }
        }
        chain.doFilter(request, response);
    }
}
