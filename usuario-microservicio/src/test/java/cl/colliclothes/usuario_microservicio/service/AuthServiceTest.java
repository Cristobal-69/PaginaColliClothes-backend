package cl.colliclothes.usuario_microservicio.service;

import cl.colliclothes.usuario_microservicio.dto.AuthResponse;
import cl.colliclothes.usuario_microservicio.dto.LoginRequest;
import cl.colliclothes.usuario_microservicio.dto.RegistroRequest;
import cl.colliclothes.usuario_microservicio.model.Rol;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.repository.UsuarioRepository;
import cl.colliclothes.usuario_microservicio.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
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
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private JwtService jwtService;

    // encoder real: así se prueba de verdad que la clave queda encriptada y que el login la compara bien
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private AuthService authService;

    private AuthService servicio() {
        if (authService == null) {
            authService = new AuthService(usuarioRepository, passwordEncoder, jwtService);
        }
        return authService;
    }

    private Usuario usuario(String correo, String clavePlana, Rol rol) {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Ana");
        u.setApellido("Soto");
        u.setCorreo(correo);
        u.setClave(passwordEncoder.encode(clavePlana));
        u.setRol(rol);
        return u;
    }

    @Test
    void registrarCreaClienteConClaveEncriptada() {
        when(usuarioRepository.existsByCorreoIgnoreCase("ana@correo.cl")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generar(any())).thenReturn("token-falso");

        AuthResponse r = servicio().registrar(new RegistroRequest(" Ana ", "Soto", " ana@correo.cl ", "secreta123"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(guardado.capture());
        assertEquals(Rol.CLIENTE, guardado.getValue().getRol());
        assertNotEquals("secreta123", guardado.getValue().getClave());
        assertTrue(passwordEncoder.matches("secreta123", guardado.getValue().getClave()));
        assertEquals("Ana", guardado.getValue().getNombre());
        assertEquals("token-falso", r.token());
        assertEquals(Rol.CLIENTE, r.rol());
    }

    @Test
    void registrarConCorreoExistenteDevuelve409() {
        when(usuarioRepository.existsByCorreoIgnoreCase("ana@correo.cl")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> servicio().registrar(new RegistroRequest("Ana", "Soto", "ana@correo.cl", "secreta123")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void loginCorrectoDevuelveTokenYRol() {
        when(usuarioRepository.findByCorreoIgnoreCase("admin@colliclothes.cl"))
                .thenReturn(Optional.of(usuario("admin@colliclothes.cl", "admin123", Rol.ADMIN)));
        when(jwtService.generar(any())).thenReturn("token-falso");

        AuthResponse r = servicio().login(new LoginRequest("admin@colliclothes.cl", "admin123"));

        assertEquals("token-falso", r.token());
        assertEquals(Rol.ADMIN, r.rol());
    }

    @Test
    void loginConClaveIncorrectaDevuelve401() {
        when(usuarioRepository.findByCorreoIgnoreCase("admin@colliclothes.cl"))
                .thenReturn(Optional.of(usuario("admin@colliclothes.cl", "admin123", Rol.ADMIN)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> servicio().login(new LoginRequest("admin@colliclothes.cl", "mala")));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(jwtService);
    }

    @Test
    void loginConCorreoInexistenteDevuelve401() {
        when(usuarioRepository.findByCorreoIgnoreCase("nadie@correo.cl")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> servicio().login(new LoginRequest("nadie@correo.cl", "cualquiera")));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}
