package cl.colliclothes.usuario_microservicio.service;

import cl.colliclothes.usuario_microservicio.dto.UsuarioRequest;
import cl.colliclothes.usuario_microservicio.dto.UsuarioResponse;
import cl.colliclothes.usuario_microservicio.model.Rol;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.de(buscar(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest datos) {
        if (datos.clave() == null || datos.clave().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña es obligatoria.");
        }
        String correo = datos.correo().trim();
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw correoDuplicado();
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(datos.nombre().trim());
        usuario.setApellido(datos.apellido().trim());
        usuario.setCorreo(correo);
        usuario.setClave(passwordEncoder.encode(datos.clave()));
        usuario.setRol(datos.rol() == null ? Rol.CLIENTE : datos.rol());
        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioRequest datos) {
        Usuario usuario = buscar(id);
        String correo = datos.correo().trim();
        if (!usuario.getCorreo().equalsIgnoreCase(correo) && usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw correoDuplicado();
        }
        usuario.setNombre(datos.nombre().trim());
        usuario.setApellido(datos.apellido().trim());
        usuario.setCorreo(correo);
        if (datos.rol() != null) {
            usuario.setRol(datos.rol());
        }
        // si no mandan clave se conserva la anterior
        if (datos.clave() != null && !datos.clave().isBlank()) {
            usuario.setClave(passwordEncoder.encode(datos.clave()));
        }
        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    /** @param solicitanteId id del ADMIN que hace la petición: no puede borrarse a sí mismo. */
    @Transactional
    public void eliminar(Long id, Long solicitanteId) {
        Usuario usuario = buscar(id);
        if (usuario.getId().equals(solicitanteId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes eliminar tu propia cuenta.");
        }
        usuarioRepository.delete(usuario);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
    }

    private ResponseStatusException correoDuplicado() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo.");
    }
}
