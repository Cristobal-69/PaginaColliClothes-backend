package cl.colliclothes.producto_microservicio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record CategoriaRequest(
        @Schema(example = "Poleras")
        @NotBlank(message = "El nombre es obligatorio.") String nombre,

        @Schema(example = "Algodón suave para todos los días.")
        String descripcion,

        @Schema(example = "/img/poleras.svg")
        String img) {
}
