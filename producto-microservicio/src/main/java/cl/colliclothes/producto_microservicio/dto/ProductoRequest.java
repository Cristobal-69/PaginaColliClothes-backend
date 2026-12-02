package cl.colliclothes.producto_microservicio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Datos de entrada para crear o actualizar un producto. */
public record ProductoRequest(
        @Schema(example = "Polera Básica Algodón")
        @NotBlank(message = "El nombre es obligatorio.") String nombre,

        @Schema(example = "Corte regular, 100% algodón.")
        String descripcion,

        @Schema(example = "1")
        @NotNull(message = "La categoría es obligatoria.") Long categoriaId,

        @Schema(example = "9990")
        @Min(value = 1, message = "El precio debe ser mayor a 0.") int precio,

        boolean oferta,

        @Schema(example = "0")
        @Min(value = 0, message = "El precio de oferta no puede ser negativo.") int precioOferta,

        @Schema(example = "40")
        @Min(value = 0, message = "El stock no puede ser negativo.") int stock,

        @Schema(example = "5")
        @Min(value = 0, message = "El stock crítico no puede ser negativo.") int stockCritico,

        @Schema(example = "S, M, L, XL")
        String talla,

        @Schema(example = "/img/productos/polera-basica-algodon.jpg")
        String img) {
}
