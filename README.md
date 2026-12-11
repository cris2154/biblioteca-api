# 🏢 Gestión de Edificios y Departamentos — API

Autor: **Huamani Yataco, Cristhian Felix**

API REST construida con **Spring Boot 4** y **Spring Data JPA** para administrar edificios y departamentos en alquiler, incluyendo subida de fotos optimizadas en WebP y fichas/contratos (PDF, TXT, MD, imagen) almacenados en base de datos.

Frontend asociado: [`biblioteca-ui`](../biblioteca-ui) (Angular + Bootstrap 5).

## Modelo de datos (JPA)

- **`Edificio`** (`edificios`): `idEdificio`, `direccion`, `telefono`, `encargado`, `cantidadDepartamentos`, `creadoEn`.
- **`Departamento`** (`departamentos`): `idDepartamento`, `cantidadHabitaciones`, `cantidadBanos`, `precioAlquiler`, `estado` (`DISPONIBLE`, `ALQUILADO`, `RESERVADO`, `MANTENIMIENTO`), `idEdificio` (FK `@ManyToOne`), `descripcion`.
- **`EdificioFoto`** (`edificio_fotos`), **`DepartamentoArchivo`** (`departamento_archivos`) y **`RegistroLog`** (`logs_actividad`): binarios `VARBINARY`/`BYTEA` y bitácora de auditoría de eventos.

## Reglas de negocio

- Dirección de edificio única (409).
- No se puede registrar un departamento si el edificio alcanzó su `cantidadDepartamentos` (409), ni reducir `cantidadDepartamentos` debajo de los ya registrados (409).
- No se puede eliminar un edificio que tenga departamentos asociados (409).
- Transiciones rápidas de estado (`/alquilar` y `/liberar`) con validación de conflictos (409).

## Endpoints

- **Edificios `/api/edificios`**: `GET ?q=`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `POST/GET/DELETE /{id}/foto`.
- **Departamentos `/api/departamentos`**: `GET ?q=&idEdificio=&estado=&minHabitaciones=&minBanos=&precioMax=`, `GET /{id}`, `GET /resumen`, `GET /estados`, `POST`, `PUT /{id}`, `PATCH /{id}/alquilar`, `PATCH /{id}/liberar`, `DELETE /{id}`, `POST/GET/DELETE /{id}/foto`, `POST/GET/DELETE /{id}/documento`.
- **Logs `/api/logs`**: `GET ?modulo=&q=` y `GET /exportar` (genera y descarga `bitacora-inmobiliaria.log`).
- **Simulación `/api/simulacion/generar`**: `POST` crea 1 edificio y 2 departamentos de prueba con fotos WebP, ficha TXT y evento en bitácora.

## Ejecutar y desplegar

```bash
./mvnw spring-boot:run          # H2 en memoria (puerto 8080)
./mvnw test                     # 13 pruebas de integración
```

En Railway usa el perfil `SPRING_PROFILES_ACTIVE=postgres`, las variables `${{Postgres.PG*}}` y `CORS_ALLOWED_ORIGINS=https://tu-frontend.up.railway.app`.
