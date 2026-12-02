package cl.colliclothes.usuario_microservicio.config;

import cl.colliclothes.usuario_microservicio.model.Rol;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crea un usuario de cada rol la primera vez que arranca con la BD vacía. */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }
        crear("Admin", "Colli", "admin@colliclothes.cl", "admin123", Rol.ADMIN);
        crear("Vera", "Vendedora", "vendedor@colliclothes.cl", "vendedor123", Rol.VENDEDOR);
        crear("Cliente", "Demo", "cliente@correo.cl", "cliente123", Rol.CLIENTE);
    }

    private void crear(String nombre, String apellido, String correo, String clave, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setApellido(apellido);
        u.setCorreo(correo);
        u.setClave(passwordEncoder.encode(clave));
        u.setRol(rol);
        usuarioRepository.save(u);
    }
}
