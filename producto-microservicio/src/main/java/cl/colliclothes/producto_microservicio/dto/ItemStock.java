package cl.colliclothes.producto_microservicio.dto;

/** Lo que manda boleta-service: qué producto y cuántas unidades. */
public record ItemStock(Long productoId, int cantidad) {
}
