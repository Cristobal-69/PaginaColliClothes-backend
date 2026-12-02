package cl.colliclothes.usuario_microservicio.security;

import cl.colliclothes.usuario_microservicio.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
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
    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.leer(header.substring(7));
                // aquí sí hay BD de usuarios: el rol se toma de ella, así un cambio de rol aplica de inmediato
                usuarioRepository.findByCorreoIgnoreCase(claims.getSubject()).ifPresent(usuario -> {
                    var autoridad = new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name());
                    var auth = new UsernamePasswordAuthenticationToken(usuario, null, List.of(autoridad));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                });
            } catch (JwtException | IllegalArgumentException e) {
                // token inválido o vencido: la request sigue sin autenticar y Spring responde 401
            }
        }
        chain.doFilter(request, response);
    }
}
