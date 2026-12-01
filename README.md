# ColliClothes — Backend (Microservicios)

Backend de la tienda de ropa **ColliClothes**, desarrollado para la **Evaluación Parcial 3 de DSY1104** (Duoc UC).
Está construido como **microservicios REST** con Spring Boot, cada uno con su propia base de datos, y se consume desde el frontend (Next.js) mediante `fetch`/`axios`.

## Tabla de contenidos

1. [Arquitectura](#arquitectura)
2. [Tecnologías](#tecnologías)
3. [Estructura del repositorio](#estructura-del-repositorio)
4. [Requisitos y puesta en marcha](#requisitos-y-puesta-en-marcha)
5. [Variables de entorno](#variables-de-entorno)
6. [Autenticación y roles](#autenticación-y-roles)
7. [Endpoints](#endpoints)
8. [Reglas de negocio](#reglas-de-negocio)
9. [Pruebas](#pruebas)
10. [Documentación Swagger](#documentación-swagger)
11. [Integración con el frontend](#integración-con-el-frontend)
12. [Flujo de trabajo en Git](#flujo-de-trabajo-en-git)
13. [Equipo](#equipo)

---

## Arquitectura

```
                        ┌────────────────────────┐
                        │  Frontend (Next.js)    │
                        │  http://localhost:3000 │
                        └───────────┬────────────┘
                     fetch / axios  │  Authorization: Bearer <JWT>
              ┌─────────────────────┴─────────────────────┐
              ▼                                           ▼
   ┌─────────────────────┐                     ┌─────────────────────┐
   │   usuario-service   │   misma JWT_SECRET  │   producto-service  │
   │      puerto 8082    │ ──────────────────► │      puerto 8081    │
   │  emite los tokens   │                     │  valida los tokens  │
   └──────────┬──────────┘                     └──────────┬──────────┘
              ▼                                           ▼
   ┌─────────────────────┐                     ┌─────────────────────┐
   │ MySQL               │                     │ MySQL               │
   │ colliclothes_usuarios│                    │ colliclothes_productos│
   └─────────────────────┘                     └─────────────────────┘
```

- **usuario-service**: registro, login, emisión de tokens JWT y administración de usuarios y roles.
- **producto-service**: catálogo de productos y categorías. Solo **valida** los tokens que emite `usuario-service` y toma el rol desde el claim `rol`.
- Los servicios son independientes: cada uno tiene su propia base de datos y se despliega por separado. Lo único compartido es la clave de firma del JWT.

Dentro de cada servicio la estructura es por capas:

```
controller  →  service  →  repository  →  MySQL
   (DTOs)     (lógica de negocio)
```

## Tecnologías

| Área | Tecnología |
|---|---|
| Lenguaje / framework | Java 21, Spring Boot 3.3.5 |
| Persistencia | Spring Data JPA (Hibernate), MySQL |
| Seguridad | Spring Security, JWT (jjwt 0.12.6), BCrypt |
| Validación | Jakarta Bean Validation |
| Documentación | springdoc-openapi (Swagger UI) |
| Pruebas | JUnit 5, Mockito, MockMvc, spring-security-test |
| Build | Maven |

## Estructura del repositorio

```
.
├── usuario-service/
│   ├── pom.xml
│   └── src/
│       ├── main/java/cl/colliclothes/usuario/
│       │   ├── config/        # Swagger, manejo de errores, datos de prueba
│       │   ├── controller/    # AuthController, UsuarioController
│       │   ├── dto/           # Requests y responses
│       │   ├── model/         # Usuario, Rol
│       │   ├── repository/
│       │   ├── security/      # JwtService, JwtFilter, SecurityConfig
│       │   └── service/       # AuthService, UsuarioService
│       └── test/
├── producto-service/
│   ├── pom.xml
│   └── src/
│       ├── main/java/cl/colliclothes/producto/
│       │   ├── config/
│       │   ├── controller/    # ProductoController, CategoriaController
│       │   ├── dto/
│       │   ├── model/         # Producto, Categoria
│       │   ├── repository/
│       │   ├── security/      # JwtService (solo valida), JwtFilter, SecurityConfig
│       │   └── service/
│       └── test/
└── README.md
```

### Usuarios de prueba (creados automáticamente)

| Rol | Correo | Clave |
|---|---|---|
| ADMIN | admin@colliclothes.cl | admin123 |
| VENDEDOR | vendedor@colliclothes.cl | vendedor123 |
| CLIENTE | cliente@correo.cl | cliente123 |

### Datos de prueba de productos

4 categorías (Poleras, Polerones, Pantalones, Accesorios) y 5 productos.

## Variables de entorno

Todas son opcionales; si no se definen se usan los valores por defecto de `application.properties`.

| Variable | Usada en | Por defecto | Descripción |
|---|---|---|---|
| `DB_USER` | ambos | `root` | Usuario de MySQL |
| `DB_PASS` | ambos | *(vacía)* | Contraseña de MySQL |
| `JWT_SECRET` | ambos | clave de desarrollo | Clave de firma del JWT. **Mínimo 32 caracteres y debe ser idéntica en ambos servicios.** |
| `CORS_ORIGEN` | ambos | `http://localhost:3000` | Origen del frontend permitido |

> En producción define siempre `JWT_SECRET` propia; no uses la de desarroll

### Ejemplos

**Login**

```bash
curl -X POST http://localhost:8082/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"correo":"admin@colliclothes.cl","clave":"admin123"}'
```

```json
{ "token": "eyJhbGciOi...", "id": 1, "nombre": "Admin", "apellido": "Colli",
  "correo": "admin@colliclothes.cl", "rol": "ADMIN" }
```

**Crear un producto (con el token del ADMIN)**

```bash
curl -X POST http://localhost:8081/api/v1/productos \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"nombre":"Polera Nueva","descripcion":"Algodón","categoriaId":1,"precio":12990,
       "oferta":true,"precioOferta":9990,"stock":20,"stockCritico":5,
       "talla":"S, M, L","img":"/img/productos/nueva.jpg"}'
```

```json
{ "id": 6, "nombre": "Polera Nueva", "descripcion": "Algodón", "categoriaId": 1,
  "categoriaNombre": "Poleras", "precio": 12990, "oferta": true, "precioOferta": 9990,
  "stock": 20, "stockCritico": 5, "talla": "S, M, L", "img": "/img/productos/nueva.jpg" }
```


**Usuarios**
- El correo es único (sin distinguir mayúsculas): si se repite, responde 409.
- La contraseña debe tener al menos 6 caracteres. Es obligatoria al crear y opcional al editar.
- Un ADMIN no puede eliminar su propia cuenta.
- Un login con correo inexistente o clave incorrecta responde igual (401), sin revelar cuál falló.


## Equipo

| Integrante | Responsabilidad |
|---|---|
| _(nombre)_ | _(por ejemplo: usuario-service)_ |
| _(nombre)_ | _(por ejemplo: producto-service)_ |
| _(nombre)_ | _(por ejemplo: integración con el frontend)_ |

