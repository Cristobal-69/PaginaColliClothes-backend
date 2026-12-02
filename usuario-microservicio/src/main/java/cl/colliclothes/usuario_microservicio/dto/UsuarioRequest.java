package cl.colliclothes.usuario_microservicio.dto;

import cl.colliclothes.usuario_microservicio.model.Rol;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Usado por el ADMIN para crear o editar usuarios. En una edición, sin clave se conserva la anterior. */
public record UsuarioRequest(
        @Schema(example = "Vera")
        @NotBlank(message = "El nombre es obligatorio.") String nombre,

        @Schema(example = "Vendedora")
        @NotBlank(message = "El apellido es obligatorio.") String apellido,

        @Schema(example = "vera@colliclothes.cl")
        @NotBlank(message = "El correo es obligatorio.") @Email(message = "El correo no es válido.") String correo,

        @Schema(example = "vendedor123", description = "Obligatoria al crear; opcional al editar")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String clave,

        @Schema(example = "VENDEDOR", description = "Si no se indica, queda como CLIENTE")
        Rol rol) {
}
