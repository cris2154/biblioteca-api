# 📚 Biblioteca API

API REST para la gestión de una biblioteca (autores, libros, préstamos y devoluciones), construida con **Spring Boot 4** y **Spring Data JPA**.

Frontend asociado: [`biblioteca-ui`](../biblioteca-ui) (Angular).

## Tecnologías

| Capa | Tecnología |
|------|------------|
| Lenguaje | Java 25 |
| Framework | Spring Boot 4.2 (Web MVC, Validation, Actuator) |
| Persistencia | Spring Data JPA + Hibernate |
| Base de datos | H2 en memoria (por defecto) · PostgreSQL 17 (perfil `postgres`) |
| Build | Maven Wrapper |
| Tests | JUnit 5 + MockMvc |

## Arquitectura

```
controller  →  service  →  repository  →  BD
   (REST)      (reglas)     (JPA)
     ↑            ↑
    dto       exception (GlobalExceptionHandler)
```

- **model**: entidades JPA `Autor` (1) ── (N) `Libro` y `LibroArchivo` (`BYTEA`/`VARBINARY` para portadas y archivos en BD), enum `GeneroLibro`.
- **repository**: `JpaRepository` + `JpaSpecificationExecutor` (filtros dinámicos), `@Query` JPQL y `@EntityGraph` (evita N+1).
- **service**: reglas de negocio transaccionales (`@Transactional`).
- **dto**: `record` de entrada (con Bean Validation) y de salida.
- **exception**: errores uniformes (404, 409, 400 con detalle por campo).
- **config**: CORS para Angular y carga de datos de ejemplo.

## Reglas de negocio

- El ISBN es único; el nombre del autor también (sin distinguir mayúsculas).
- No se puede eliminar un autor que tenga libros asociados (409).
- Prestar un ejemplar descuenta stock; si el stock es 0 → 409.
- `disponible` se calcula automáticamente a partir del stock (`@PrePersist` / `@PreUpdate`).

## Ejecutar

```bash
# H2 en memoria (sin instalar nada más)
./mvnw spring-boot:run

# PostgreSQL con Docker
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

- API: http://localhost:8080/api
- Consola H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:biblioteca_db`, usuario `sa`)

```bash
./mvnw test   # pruebas de integración
```

## Endpoints

### Autores `/api/autores`

| Método | Ruta | Descripción |
|--------|------|-------------|
| GET | `/api/autores?q=` | Lista autores (búsqueda por nombre) |
| GET | `/api/autores/{id}` | Detalle |
| POST | `/api/autores` | Crear |
| PUT | `/api/autores/{id}` | Actualizar |
| DELETE | `/api/autores/{id}` | Eliminar (si no tiene libros) |

### Libros `/api/libros`

| Método | Ruta | Descripción |
|--------|------|-------------|
| GET | `/api/libros?q=&genero=&autorId=&soloDisponibles=` | Lista con filtros |
| GET | `/api/libros/{id}` | Detalle |
| GET | `/api/libros/resumen` | Totales para el dashboard |
| GET | `/api/libros/generos` | Catálogo de géneros |
| POST | `/api/libros` | Crear |
| PUT | `/api/libros/{id}` | Actualizar |
| PATCH | `/api/libros/{id}/prestar` | Prestar un ejemplar |
| PATCH | `/api/libros/{id}/devolver` | Devolver un ejemplar |
| `GET` | `/api/libros/{id}/portada?download=` | Ver o descargar portada (WebP/PNG/JPG) |
| `POST` | `/api/libros/{id}/portada` | Subir portada (`multipart/form-data`, máx. 1 MB) |
| `DELETE` | `/api/libros/{id}/portada` | Eliminar portada |
| `GET` | `/api/libros/{id}/archivo?download=` | Leer en línea o descargar archivo (PDF, TXT, MD, imagen) |
| `POST` | `/api/libros/{id}/archivo` | Subir archivo de lectura (`multipart/form-data`, máx. 3 MB) |
| `DELETE` | `/api/libros/{id}/archivo` | Eliminar archivo |
| DELETE | `/api/libros/{id}` | Eliminar |

### Ejemplo

```bash
curl -X POST http://localhost:8080/api/libros \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Rayuela","isbn":"978-8437604572","anioPublicacion":1963,"genero":"NOVELA","stock":3,"autorId":1}'
```

Respuesta de error (400):

```json
{
  "timestamp": "2026-12-11T09:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Los datos enviados contienen errores de validación.",
  "path": "/api/libros",
  "fieldErrors": { "titulo": "El título del libro es obligatorio" }
}
```

## Despliegue en Railway

El repositorio incluye `Dockerfile` (multi-stage con Java 25) y `railway.json` con healthcheck en `/actuator/health`.

1. En Railway, crea un servicio desde este repositorio (`New Project → Deploy from GitHub repo`).
2. Agrega una base de datos **PostgreSQL** en el mismo proyecto y configura en el servicio de la API:
   - `SPRING_PROFILES_ACTIVE=postgres`
   - `PGHOST=${{Postgres.PGHOST}}`
   - `PGPORT=${{Postgres.PGPORT}}`
   - `PGDATABASE=${{Postgres.PGDATABASE}}`
   - `PGUSER=${{Postgres.PGUSER}}`
   - `PGPASSWORD=${{Postgres.PGPASSWORD}}`
   - `CORS_ALLOWED_ORIGINS=https://tu-frontend.up.railway.app`
3. Si quieres probar rápido sin PostgreSQL, no configures `SPRING_PROFILES_ACTIVE`: arrancará con H2 en memoria y datos de ejemplo.
4. Genera el dominio público del servicio (**Settings → Networking → Generate Domain**) y úsalo en la variable `API_URL` del frontend (`https://tu-api.up.railway.app/api`).
