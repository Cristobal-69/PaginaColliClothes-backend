package cl.colliclothes.usuario.dto;

import cl.colliclothes.usuario.model.Rol;

public record AuthResponse(
        String token,
        Long id,
        String nombre,
        String apellido,
        String correo,
        Rol rol) {
}
