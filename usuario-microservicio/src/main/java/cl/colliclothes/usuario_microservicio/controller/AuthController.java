package cl.colliclothes.usuario_microservicio.controller;

import cl.colliclothes.usuario_microservicio.dto.AuthResponse;
import cl.colliclothes.usuario_microservicio.dto.LoginRequest;
import cl.colliclothes.usuario_microservicio.dto.RegistroRequest;
import cl.colliclothes.usuario_microservicio.dto.UsuarioResponse;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Registro, login y renovación del token JWT")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Crea una cuenta de cliente y devuelve su token (público)")
    @ApiResponse(responseCode = "201", description = "Cuenta creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "409", description = "El correo ya está registrado")
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registro(@Valid @RequestBody RegistroRequest req) {
        return authService.registrar(req);
    }

    @Operation(summary = "Inicia sesión y devuelve el token JWT (público)")
    @ApiResponse(responseCode = "200", description = "Login correcto")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @Operation(summary = "Entrega un token nuevo a partir de uno vigente (autenticado)")
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido")
    @PostMapping("/renovar")
    public AuthResponse renovar(@AuthenticationPrincipal Usuario usuario) {
        return authService.renovar(usuario);
    }

    @Operation(summary = "Datos del usuario dueño del token (autenticado)")
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido")
    @GetMapping("/me")
    public UsuarioResponse me(@AuthenticationPrincipal Usuario usuario) {
        return UsuarioResponse.de(usuario);
    }
}
