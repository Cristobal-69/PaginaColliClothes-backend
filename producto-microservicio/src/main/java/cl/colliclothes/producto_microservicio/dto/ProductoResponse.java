package cl.colliclothes.producto_microservicio.dto;

import cl.colliclothes.producto_microservicio.model.Producto;

public record ProductoResponse(
        Long id,
        String nombre,
        String descripcion,
        Long categoriaId,
        String categoriaNombre,
        int precio,
        boolean oferta,
        int precioOferta,
        int stock,
        int stockCritico,
        String talla,
        String img) {

    public static ProductoResponse de(Producto p) {
        return new ProductoResponse(
                p.getId(), p.getNombre(), p.getDescripcion(),
                p.getCategoria().getId(), p.getCategoria().getNombre(),
                p.getPrecio(), p.isOferta(), p.getPrecioOferta(),
                p.getStock(), p.getStockCritico(), p.getTalla(), p.getImg());
    }
}
