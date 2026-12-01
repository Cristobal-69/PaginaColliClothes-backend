package cl.colliclothes.usuario.dto;

import cl.colliclothes.usuario.model.Rol;
import cl.colliclothes.usuario.model.Usuario;

/** Nunca incluye la contraseña. */
public record UsuarioResponse(Long id, String nombre, String apellido, String correo, Rol rol) {

    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getApellido(), u.getCorreo(), u.getRol());
    }
}
