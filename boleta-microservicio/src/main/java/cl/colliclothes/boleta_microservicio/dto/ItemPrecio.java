package cl.colliclothes.boleta_microservicio.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ItemPrecio(Long productoId, String nombre, int precioUnitario, int cantidad) {
}
