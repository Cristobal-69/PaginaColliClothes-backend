package cl.colliclothes.usuario_microservicio.dto;

import cl.colliclothes.usuario_microservicio.model.Rol;

public record AuthResponse(
        String token,
        Long id,
        String nombre,
        String apellido,
        String correo,
        Rol rol) {
}
