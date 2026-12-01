# ColliClothes — Microservicio de Productos (Evaluación Parcial 3, DSY1104)

API REST con **Spring Boot 3.3 + MySQL + Spring Security (JWT) + Swagger** que administra el catálogo
(`PRODUCTO` y `CATEGORIA`). Es independiente del resto del sistema y tiene su **propia base de datos**.

## Cómo correrlo

1. Java 17+ y MySQL en `localhost:3306`.
2. Variables opcionales: `DB_USER`, `DB_PASS`, `JWT_SECRET`, `CORS_ORIGEN`.
   **`JWT_SECRET` debe ser la misma clave que usa el servicio que emite los tokens (login).**
3. `mvn spring-boot:run`  → corre en **http://localhost:8081**
4. Swagger: http://localhost:8081/swagger-ui.html
5. Tests: `mvn test`

La BD `colliclothes_productos` se crea sola y se llena con 4 categorías y 5 productos la primera vez.

## Arquitectura

```
controller  →  service  →  repository  →  MySQL
   (DTOs)     (reglas de negocio)
security: JwtFilter valida el token y toma el rol del claim "rol" (ADMIN | VENDEDOR | CLIENTE)
```

Este servicio **no emite tokens**, solo los valida. No necesita tabla de usuarios: el rol viaja firmado en el JWT.

## Endpoints (`/api/v1`)

| Método | Ruta | Descripción | Público | Roles | Respuestas |
|---|---|---|---|---|---|
| GET | `/productos?categoriaId=` | Lista productos (filtro opcional) | Sí | — | 200 |
| GET | `/productos/ofertas` | Productos en oferta | Sí | — | 200 |
| GET | `/productos/criticos` | Stock ≤ stock crítico | No | ADMIN | 200, 401, 403 |
| GET | `/productos/{id}` | Detalle | Sí | — | 200, 404 |
| POST | `/productos` | Crea producto | No | ADMIN | 201, 400, 401, 403 |
| PUT | `/productos/{id}` | Actualiza producto | No | ADMIN | 200, 400, 401, 403, 404 |
| DELETE | `/productos/{id}` | Elimina producto | No | ADMIN | 204, 401, 403, 404 |
| GET | `/categorias` | Lista categorías | Sí | — | 200 |
| GET | `/categorias/{id}` | Detalle | Sí | — | 200, 404 |
| POST | `/categorias` | Crea categoría | No | ADMIN | 201, 400, 401, 403, 409 |
| PUT | `/categorias/{id}` | Actualiza categoría | No | ADMIN | 200, 400, 401, 403, 404, 409 |
| DELETE | `/categorias/{id}` | Elimina categoría sin productos | No | ADMIN | 204, 401, 403, 404, 409 |

El VENDEDOR ve la lista y el detalle de productos (endpoints públicos); no tiene acceso a nada más de este servicio.

## Reglas de negocio

- `nombre` obligatorio, `precio` ≥ 1, `stock` y `stockCritico` ≥ 0, la categoría debe existir (si no, 400).
- Si `oferta = true`, `precioOferta` debe ser > 0 y menor al `precio` (si no, 400). Si `oferta = false`, `precioOferta` se guarda en 0.
- No se puede crear una categoría con nombre repetido (409) ni borrar una con productos (409).

## Ejemplos

Crear producto (ADMIN):

```bash
curl -X POST http://localhost:8081/api/v1/productos \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"nombre":"Polera Nueva","descripcion":"Algodón","categoriaId":1,"precio":12990,
       "oferta":true,"precioOferta":9990,"stock":20,"stockCritico":5,"talla":"S, M, L","img":"/img/productos/nueva.jpg"}'
```

Respuesta `201`:

```json
{"id":6,"nombre":"Polera Nueva","descripcion":"Algodón","categoriaId":1,"categoriaNombre":"Poleras",
 "precio":12990,"oferta":true,"precioOferta":9990,"stock":20,"stockCritico":5,"talla":"S, M, L","img":"/img/productos/nueva.jpg"}
```

Error de validación `400`:

```json
{"status":400,"message":"Hay campos inválidos.","errores":{"precio":"El precio debe ser mayor a 0."}}
```

## Integración con el frontend

El frontend actual guarda la categoría como texto (`"poleras"`). Este servicio usa ids numéricos: la respuesta trae
`categoriaId` y `categoriaNombre`, y al crear/editar se envía `categoriaId`. El token se manda en `Authorization: Bearer <token>`
y el CORS permite el origen definido en `CORS_ORIGEN` (por defecto `http://localhost:3000`).
