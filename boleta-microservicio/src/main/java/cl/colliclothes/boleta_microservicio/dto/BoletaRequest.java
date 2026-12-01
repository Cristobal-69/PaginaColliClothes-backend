package cl.colliclothes.boleta_microservicio.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BoletaRequest(
        @NotBlank String clienteNombre,
        @NotBlank String clienteApellido,
        @NotBlank @Email String clienteCorreo,
        @NotBlank String calle,
        String depto,
        @NotBlank String region,
        @NotBlank String comuna,
        String indicaciones,
        boolean pagoExitoso,
        @NotEmpty @Valid List<ItemRequest> items) {
}
