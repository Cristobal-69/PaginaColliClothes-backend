package cl.colliclothes.producto_microservicio.dto;

/** Lo que responde a boleta-service: nombre y precio vigente (con oferta si corresponde) de cada ítem. */
public record ItemPrecio(Long productoId, String nombre, int precioUnitario, int cantidad) {
}
