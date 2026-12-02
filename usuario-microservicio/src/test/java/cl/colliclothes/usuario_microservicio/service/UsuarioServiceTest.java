package cl.colliclothes.usuario_microservicio.service;

import cl.colliclothes.usuario_microservicio.dto.UsuarioRequest;
import cl.colliclothes.usuario_microservicio.dto.UsuarioResponse;
import cl.colliclothes.usuario_microservicio.model.Rol;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private UsuarioService usuarioService;

    @BeforeEach
    void preparar() {
        usuarioService = new UsuarioService(usuarioRepository, passwordEncoder);
    }

    private Usuario existente(long id, String correo, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Vera");
        u.setApellido("Vendedora");
        u.setCorreo(correo);
        u.setClave(passwordEncoder.encode("vieja123"));
        u.setRol(rol);
        return u;
    }

    @Test
    void crearEncriptaLaClaveYAsignaElRol() {
        when(usuarioRepository.existsByCorreoIgnoreCase("vera@colliclothes.cl")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(5L);
            assertTrue(passwordEncoder.matches("vendedor123", u.getClave()));
            return u;
        });

        UsuarioResponse r = usuarioService.crear(
                new UsuarioRequest("Vera", "Vendedora", "vera@colliclothes.cl", "vendedor123", Rol.VENDEDOR));

        assertEquals(5L, r.id());
        assertEquals(Rol.VENDEDOR, r.rol());
    }

    @Test
    void crearSinRolQuedaComoCliente() {
        when(usuarioRepository.existsByCorreoIgnoreCase(any())).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse r = usuarioService.crear(new UsuarioRequest("A", "B", "a@b.cl", "secreta123", null));

        assertEquals(Rol.CLIENTE, r.rol());
    }

    @Test
    void crearSinClaveDevuelve400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> usuarioService.crear(new UsuarioRequest("A", "B", "a@b.cl", null, Rol.CLIENTE)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void crearConCorreoRepetidoDevuelve409() {
        when(usuarioRepository.existsByCorreoIgnoreCase("a@b.cl")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> usuarioService.crear(new UsuarioRequest("A", "B", "a@b.cl", "secreta123", Rol.CLIENTE)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void actualizarSinClaveConservaLaAnterior() {
        Usuario u = existente(2L, "vera@colliclothes.cl", Rol.VENDEDOR);
        String claveAnterior = u.getClave();
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(u));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse r = usuarioService.actualizar(2L,
                new UsuarioRequest("Vera", "Nueva", "vera@colliclothes.cl", null, Rol.ADMIN));

        assertEquals(claveAnterior, u.getClave());
        assertEquals("Nueva", r.apellido());
        assertEquals(Rol.ADMIN, r.rol());
    }

    @Test
    void actualizarConClaveNuevaLaEncripta() {
        Usuario u = existente(2L, "vera@colliclothes.cl", Rol.VENDEDOR);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(u));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        usuarioService.actualizar(2L, new UsuarioRequest("Vera", "V", "vera@colliclothes.cl", "nueva1234", null));

        assertTrue(passwordEncoder.matches("nueva1234", u.getClave()));
        assertEquals(Rol.VENDEDOR, u.getRol()); // sin rol en el request se mantiene el actual
    }

    @Test
    void actualizarConCorreoDeOtroUsuarioDevuelve409() {
        Usuario u = existente(2L, "vera@colliclothes.cl", Rol.VENDEDOR);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(u));
        when(usuarioRepository.existsByCorreoIgnoreCase("admin@colliclothes.cl")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> usuarioService.actualizar(2L,
                        new UsuarioRequest("Vera", "V", "admin@colliclothes.cl", null, null)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void actualizarInexistenteDevuelve404() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> usuarioService.actualizar(9L, new UsuarioRequest("A", "B", "a@b.cl", null, null)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void eliminarOtroUsuarioFunciona() {
        Usuario u = existente(2L, "vera@colliclothes.cl", Rol.VENDEDOR);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(u));

        usuarioService.eliminar(2L, 1L);

        verify(usuarioRepository).delete(u);
    }

    @Test
    void eliminarLaPropiaCuentaDevuelve409() {
        Usuario u = existente(1L, "admin@colliclothes.cl", Rol.ADMIN);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(u));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> usuarioService.eliminar(1L, 1L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(usuarioRepository, never()).delete(any());
    }

    @Test
    void eliminarInexistenteDevuelve404() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> usuarioService.eliminar(9L, 1L));
    }
}
