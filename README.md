# MS-Comentarios

[![CI](https://github.com/Home-Rent-Solution/MS-Comentarios/actions/workflows/ci.yml/badge.svg)](https://github.com/Home-Rent-Solution/MS-Comentarios/actions/workflows/ci.yml)

Microservicio de **reseñas y puntuaciones** de [Home Rent Solution](https://github.com/Home-Rent-Solution). Guarda las reseñas de 1 a 5 estrellas que los inquilinos dejan sobre las propiedades que arrendaron. El [frontend](https://github.com/HomeRentSolutionII/homerentsolution-web) las muestra en el detalle de cada propiedad.

## Reglas de negocio

- Cualquier visitante puede leer las reseñas de una propiedad, sin iniciar sesión.
- Solo publica un **inquilino que arrendó la propiedad**: necesita una reserva **Confirmada** o **Finalizada** de ella, lo que se consulta a MS-Reservas.
- **Una reseña por inquilino y propiedad.**
- El autor se toma de la sesión: el API Gateway envía el correo del usuario en la cabecera `X-Usuario-Correo`. No importa qué id de inquilino mande el cliente.
- El autor se muestra abreviado: "Camila Rojas" → "Camila R.".

## Endpoints

Base: `/api/v1/comentarios`, a través del API Gateway (`http://localhost:8090`).

| Método | Ruta | Quién puede | Qué hace |
|---|---|---|---|
| GET | `/propiedad/{idPropiedad}` | Cualquiera | Reseñas de una propiedad, de la más nueva a la más antigua, con el autor abreviado |
| POST | `/` | Inquilino | Publica una reseña, aplicando las reglas de arriba |
| GET | `/` | Administrador | Lista todas las reseñas |
| GET | `/{idComentario}` | Administrador | Una reseña por su id |
| PUT | `/{idComentario}` | Administrador | Edita una reseña |
| DELETE | `/{idComentario}` | Administrador | Borra una reseña |

Ejemplo para publicar:

```http
POST /api/v1/comentarios
Authorization: Bearer <token de un inquilino>
Content-Type: application/json

{ "idPropiedad": 2, "puntuacion": 5, "comentario": "Excelente ubicación y muy limpia." }
```

Si no se cumple una regla, responde **400** con el motivo, por ejemplo `{"error": "Solo puedes comentar propiedades que hayas arrendado"}` o `{"error": "Ya publicaste un comentario para esta propiedad"}`.

## Modelo de datos

Base `db_comentarios`, tabla `comentarios`:

| Columna | Tipo | Notas |
|---|---|---|
| `id_comentario` | BIGINT | Clave primaria, autoincremental |
| `puntuacion` | INT | De 1 a 5, obligatoria |
| `comentario` | VARCHAR(500) | Obligatorio |
| `id_propiedad` | BIGINT | Id de la propiedad en MS-Propiedades |
| `id_inquilino` | BIGINT | Id del inquilino en MS-Inquilinos |

Cada microservicio tiene su propia base, así que no hay claves foráneas entre ellas: las referencias se validan llamando al servicio dueño de cada dato.

## Comunicación con otros servicios (OpenFeign)

| Servicio | Para qué |
|---|---|
| MS-Inquilinos (:8083) | Valida que el inquilino exista y no esté bloqueado; obtiene su id a partir del correo y su nombre para mostrarlo |
| MS-Propiedades (:8081) | Valida que la propiedad exista |
| MS-Reservas (:8084) | Comprueba que el inquilino arrendó la propiedad |

## Cómo levantarlo

Requisitos: **Java 25** y **MySQL** (usuario `root` sin contraseña, o la URL en la variable `DB_URL`).

```powershell
.\mvnw.cmd spring-boot:run
```

- Puerto: **8080**.
- Crea la base `db_comentarios` si no existe y la primera vez carga 3 reseñas de ejemplo.
- Swagger: http://localhost:8080/doc/swagger-ui.html, o el de todos los servicios en http://localhost:8090/swagger-ui.html.
- Para el sistema completo, ver el repo [Infraestructura](https://github.com/Home-Rent-Solution/Infraestructura).

## Pruebas

```powershell
.\mvnw.cmd test
```

17 pruebas con JUnit 5, Mockito y MockMvc (servicio, controlador y arranque de la aplicación), sobre H2 en memoria (perfil `test`). Se ejecutan solas en cada push con GitHub Actions.

## Tecnologías

Java 25 · Spring Boot 3.4.5 · Spring Data JPA · MySQL 8 · OpenFeign · Eureka Client · springdoc-openapi (Swagger) · Lombok · JUnit 5 · Mockito · H2