package cl.colliclothes.producto_microservicio.dto;

import cl.colliclothes.producto_microservicio.model.Categoria;

public record CategoriaResponse(Long id, String nombre, String descripcion, String img) {

    public static CategoriaResponse de(Categoria c) {
        return new CategoriaResponse(c.getId(), c.getNombre(), c.getDescripcion(), c.getImg());
    }
}
