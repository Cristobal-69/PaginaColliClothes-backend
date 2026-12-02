package cl.colliclothes.producto_microservicio.security;

/** Datos del token. El id puede venir nulo si el servicio de login no lo incluye en el claim "uid". */
public record AuthUser(Long id, String correo, String rol) {
}
