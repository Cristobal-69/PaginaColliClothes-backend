package cl.colliclothes.usuario_microservicio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
        @Schema(example = "Ana")
        @NotBlank(message = "El nombre es obligatorio.") String nombre,

        @Schema(example = "Soto")
        @NotBlank(message = "El apellido es obligatorio.") String apellido,

        @Schema(example = "ana@correo.cl")
        @NotBlank(message = "El correo es obligatorio.") @Email(message = "El correo no es válido.") String correo,

        @Schema(example = "secreta123")
        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String clave) {
}
