package cl.colliclothes.usuario_microservicio.controller;

import cl.colliclothes.usuario_microservicio.dto.UsuarioRequest;
import cl.colliclothes.usuario_microservicio.dto.UsuarioResponse;
import cl.colliclothes.usuario_microservicio.model.Usuario;
import cl.colliclothes.usuario_microservicio.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Gestión de cuentas y roles (solo ADMIN)")
@ApiResponse(responseCode = "401", description = "Sin token o token inválido")
@ApiResponse(responseCode = "403", description = "El rol no tiene permiso")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @Operation(summary = "Lista todos los usuarios (ADMIN)")
    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @Operation(summary = "Detalle de un usuario (ADMIN)")
    @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
    @GetMapping("/{id}")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return usuarioService.obtener(id);
    }

    @Operation(summary = "Crea un usuario con el rol indicado (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Usuario creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "409", description = "El correo ya está registrado")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest usuario) {
        return usuarioService.crear(usuario);
    }

    @Operation(summary = "Actualiza un usuario; sin clave se conserva la anterior (ADMIN)")
    @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
    @ApiResponse(responseCode = "409", description = "El correo ya está registrado")
    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest usuario) {
        return usuarioService.actualizar(id, usuario);
    }

    @Operation(summary = "Elimina un usuario; no puedes eliminarte a ti mismo (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Usuario eliminado")
    @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
    @ApiResponse(responseCode = "409", description = "Intento de eliminar la propia cuenta")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Usuario solicitante) {
        usuarioService.eliminar(id, solicitante.getId());
    }
}
