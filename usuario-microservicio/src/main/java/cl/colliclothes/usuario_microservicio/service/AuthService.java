package cl.colliclothes.usuario_microservicio.service;

import cl.colliclothes.usuario_microservicio.dto.AuthResponse;
import cl.colliclothes.usuario_microservicio.dto.LoginRequest;
import cl.colliclothes.usuario_microservicio.dto.RegistroRequest;
import cl.colliclothes.usuario_microservicio.model.Rol;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.repository.UsuarioRepository;
import cl.colliclothes.usuario_microservicio.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse registrar(RegistroRequest req) {
        String correo = req.correo().trim();
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo.");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(req.nombre().trim());
        usuario.setApellido(req.apellido().trim());
        usuario.setCorreo(correo);
        usuario.setClave(passwordEncoder.encode(req.clave()));
        usuario.setRol(Rol.CLIENTE); // el registro público nunca puede crear admins
        return respuesta(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        // mismo mensaje si el correo no existe o la clave es incorrecta: no se revela cuál falló
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(req.correo().trim())
                .filter(u -> passwordEncoder.matches(req.clave(), u.getClave()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos."));
        return respuesta(usuario);
    }

    /** Emite un token nuevo para quien todavía tiene uno vigente. */
    public AuthResponse renovar(Usuario usuario) {
        return respuesta(usuario);
    }

    private AuthResponse respuesta(Usuario u) {
        return new AuthResponse(jwtService.generar(u), u.getId(), u.getNombre(), u.getApellido(), u.getCorreo(), u.getRol());
    }
}
