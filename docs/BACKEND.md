# Backend EV4

Microservicio demostrativo para el parcial 4, ubicado en `backend/mpaz-service`.

## Tecnología

- Java 17, Spring Boot 3.3.5, Maven 3.9.16.
- Spring Web, Spring Data JPA, Validation, H2.
- Base H2 en archivo `./data/mpaz` con `AUTO_SERVER=TRUE`; consola H2 habilitada.
- Los archivos de fotos se escriben en `./data/photos`; el directorio se puede cambiar con `mpaz.photos.dir`.
- Capa de servicio: `WorkService`, `SubmissionService` y `PhotoService`; los controladores solo validan y delegan.
- Puerto 8080. CORS abierto solo para la demostración local.
- Sin autenticación: no debe usarse en producción.

## Ejecutar

```powershell
cd backend\mpaz-service
mvn spring-boot:run
```

Desde el emulador Android la URL base es `http://10.0.2.2:8080/`. Desde el equipo anfitrión es `http://localhost:8080/`. En un teléfono físico se debe reemplazar `10.0.2.2` por la IP de la máquina que ejecuta el servicio; `network_security_config.xml` ya permite HTTP local.

## Datos semilla

`DataInitializer` crea dos trabajos demostrativos (“Reseña de un cuento de Marcela Paz” y “Problemas con unidades y decenas”) y una entrega no publicada. Solo se insertan si la tabla `works` está vacía; por eso reiniciar el servicio conserva los cambios hechos desde la app.

## Pruebas

```powershell
mvn test
```

Resultado verificado el 27 de noviembre de 2026: 5 pruebas correctas, 0 fallos. `WorkControllerTest` cubre listado, creación, actualización/eliminación y validación; `SubmissionControllerTest` cubre el filtro por `workId`; `PhotoControllerTest` cubre la subida multipart y el listado. `mvn package` dejó el jar ejecutable y `GET /api/health` respondió `UP` con el servicio en marcha.

Los DTOs, entidades y controladores están documentados en [Endpoints](ENDPOINTS.md).
