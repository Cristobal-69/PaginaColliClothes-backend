# ColliClothes — Microservicio de Usuarios (Evaluación Parcial 3, DSY1104)

API REST con **Spring Boot 4.2 + Java 21 + MySQL + Spring Security (JWT) + Swagger** para registro, login y
administración de usuarios y roles. Es el servicio que **emite los tokens JWT**; `producto-microservicio` y
`boleta-microservicio` solo los validan con la misma clave.

Misma estructura, versiones y convenciones que `boleta-microservicio`.

## Cómo correrlo

1. Java 21 y MySQL en `localhost:3306`.
2. Variables opcionales: `DB_USER`, `DB_PASS`, `JWT_SECRET`, `CORS_ORIGEN`.
   **`JWT_SECRET` debe ser idéntica en los tres microservicios.**
3. `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`) → corre en **http://localhost:8082**
4. Swagger: http://localhost:8082/swagger-ui.html
5. Tests: `./mvnw test`

La BD `colli_usuarios` se crea sola y se cargan 3 usuarios de prueba la primera vez:

| Rol | Correo | Clave |
|---|---|---|
| ADMIN | admin@colliclothes.cl | admin123 |
| VENDEDOR | vendedor@colliclothes.cl | vendedor123 |
| CLIENTE | cliente@correo.cl | cliente123 |

## Token JWT

Firmado con HS256, dura 1 hora (`jwt.expiration-ms`) y lleva:

| Claim | Contenido | Quién lo usa |
|---|---|---|
| `sub` | correo del usuario | todos |
| `rol` | `ADMIN`, `VENDEDOR` o `CLIENTE` | producto y boleta |
| `uid` | id del usuario | boleta (dueño de cada boleta) |

Se envía como `Authorization: Bearer <token>`.

## Endpoints (`/api/v1`)

| Método | Ruta | Descripción | Acceso | Respuestas |
|---|---|---|---|---|
| POST | `/auth/registro` | Crea cuenta CLIENTE y devuelve token | Público | 201, 400, 409 |
| POST | `/auth/login` | Inicia sesión y devuelve token | Público | 200, 400, 401 |
| POST | `/auth/renovar` | Token nuevo a partir de uno vigente | Autenticado | 200, 401 |
| GET | `/auth/me` | Datos del dueño del token | Autenticado | 200, 401 |
| GET | `/usuarios` | Lista usuarios | ADMIN | 200, 401, 403 |
| GET | `/usuarios/{id}` | Detalle | ADMIN | 200, 401, 403, 404 |
| POST | `/usuarios` | Crea usuario con rol | ADMIN | 201, 400, 401, 403, 409 |
| PUT | `/usuarios/{id}` | Actualiza (sin clave conserva la anterior) | ADMIN | 200, 400, 401, 403, 404, 409 |
| DELETE | `/usuarios/{id}` | Elimina usuario | ADMIN | 204, 401, 403, 404, 409 |

## Seguridad y reglas de negocio

- Contraseñas con **BCrypt**; nunca se devuelven.
- El registro público siempre crea CLIENTE; solo un ADMIN puede asignar otros roles.
- El rol se lee de la BD en cada petición, así un cambio de rol aplica de inmediato.
- Login con correo inexistente o clave mala responde igual (401).
- Correo único sin distinguir mayúsculas (409). Clave de al menos 6 caracteres; obligatoria al crear, opcional al editar.
- Un ADMIN no puede eliminar su propia cuenta (409).
- Sesión stateless, CSRF desactivado, lo no declarado queda denegado (`denyAll`).

## Ejemplos

```bash
curl -X POST http://localhost:8082/api/v1/auth/login -H "Content-Type: application/json" \
  -d '{"correo":"admin@colliclothes.cl","clave":"admin123"}'
```

```json
{"token":"eyJhbGciOi...","id":1,"nombre":"Admin","apellido":"Colli","correo":"admin@colliclothes.cl","rol":"ADMIN"}
```

```bash
curl -X POST http://localhost:8082/api/v1/usuarios -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Vera","apellido":"Vendedora","correo":"vera@colliclothes.cl","clave":"vendedor123","rol":"VENDEDOR"}'
```

## Pruebas

No necesitan MySQL ni levantar Spring:

| Clase | Qué cubre |
|---|---|
| `AuthServiceTest` | registro, login, clave encriptada, errores 401/409 |
| `UsuarioServiceTest` | CRUD, conservar clave, correo duplicado, no borrarse a sí mismo |
| `JwtServiceTest` | claims `rol` y `uid`, firma inválida, token vencido |
| `JwtFilterTest` | autenticación por token, el rol sale de la BD, token malo o usuario borrado |
| `AuthControllerTest` / `UsuarioControllerTest` | códigos HTTP, validación de campos, la clave nunca se devuelve |
