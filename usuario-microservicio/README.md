# ColliClothes — Microservicio de Usuarios (Evaluación Parcial 3, DSY1104)

API REST con **Spring Boot 3.3 + MySQL + Spring Security (JWT) + Swagger** para registro, login y
administración de usuarios y roles. Es el servicio que **emite los tokens JWT**; los demás microservicios
(producto, boleta…) solo los validan con la misma clave.

## Cómo correrlo

1. Java 17+ y MySQL en `localhost:3306`.
2. Variables opcionales: `DB_USER`, `DB_PASS`, `JWT_SECRET`, `CORS_ORIGEN`.
   **`JWT_SECRET` debe ser idéntica en todos los microservicios.**
3. `mvn spring-boot:run` → corre en **http://localhost:8082**
4. Swagger: http://localhost:8082/swagger-ui.html
5. Tests: `mvn test`

La BD `colliclothes_usuarios` se crea sola y se cargan 3 usuarios de prueba la primera vez:

| Rol | Correo | Clave |
|---|---|---|
| ADMIN | admin@colliclothes.cl | admin123 |
| VENDEDOR | vendedor@colliclothes.cl | vendedor123 |
| CLIENTE | cliente@correo.cl | cliente123 |

## Seguridad

- Contraseñas guardadas con **BCrypt**; nunca se devuelven en ninguna respuesta.
- El token (HS256) lleva el correo (`sub`) y el rol (`rol`), y dura 1 hora (`jwt.expiration-ms`).
- Se envía en `Authorization: Bearer <token>`.
- El rol se lee de la BD en cada petición, así un cambio de rol aplica de inmediato.
- El registro público siempre crea CLIENTE; solo un ADMIN puede crear usuarios con otro rol.
- Login con correo inexistente o clave mala responde igual (401), sin revelar cuál falló.

## Endpoints (`/api/v1`)

| Método | Ruta | Descripción | Público | Roles | Respuestas |
|---|---|---|---|---|---|
| POST | `/auth/registro` | Crea cuenta CLIENTE y devuelve token | Sí | — | 201, 400, 409 |
| POST | `/auth/login` | Inicia sesión y devuelve token | Sí | — | 200, 400, 401 |
| POST | `/auth/renovar` | Token nuevo a partir de uno vigente | No | cualquiera autenticado | 200, 401 |
| GET | `/auth/me` | Datos del dueño del token | No | cualquiera autenticado | 200, 401 |
| GET | `/usuarios` | Lista usuarios | No | ADMIN | 200, 401, 403 |
| GET | `/usuarios/{id}` | Detalle | No | ADMIN | 200, 401, 403, 404 |
| POST | `/usuarios` | Crea usuario con rol | No | ADMIN | 201, 400, 401, 403, 409 |
| PUT | `/usuarios/{id}` | Actualiza (sin clave conserva la anterior) | No | ADMIN | 200, 400, 401, 403, 404, 409 |
| DELETE | `/usuarios/{id}` | Elimina usuario | No | ADMIN | 204, 401, 403, 404, 409 |

## Reglas de negocio

- Correo único (sin distinguir mayúsculas) → 409 si se repite.
- Contraseña de al menos 6 caracteres; obligatoria al crear, opcional al editar.
- Un ADMIN no puede eliminar su propia cuenta (409).

## Ejemplos

```bash
# Login
curl -X POST http://localhost:8082/api/v1/auth/login -H "Content-Type: application/json" \
  -d '{"correo":"admin@colliclothes.cl","clave":"admin123"}'
```

```json
{"token":"eyJhbGciOi...","id":1,"nombre":"Admin","apellido":"Colli","correo":"admin@colliclothes.cl","rol":"ADMIN"}
```

```bash
# Crear un vendedor (con el token del ADMIN)
curl -X POST http://localhost:8082/api/v1/usuarios -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Vera","apellido":"Vendedora","correo":"vera@colliclothes.cl","clave":"vendedor123","rol":"VENDEDOR"}'
```

Error de validación `400`:

```json
{"status":400,"message":"Hay campos inválidos.","errores":{"correo":"El correo no es válido."}}
```

## Integración con los otros servicios

1. El frontend llama a `POST :8082/api/v1/auth/login` y guarda el `token`.
2. Para productos, manda ese mismo token a `producto-service` (`:8081`), que lo valida con la misma `JWT_SECRET` y usa el claim `rol`.
3. El frontend actual maneja roles `"admin" | "cliente"` en minúscula; el backend responde `ADMIN | VENDEDOR | CLIENTE`, hay que mapearlos.
