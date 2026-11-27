# Backend EV4

El microservicio `backend/mpaz-service` usa Java 17, Maven, Spring Boot, JPA y H2. La base persistente queda en `./data/mpaz` y los archivos de imágenes en `./data/photos`, relativos al directorio de ejecución.

```powershell
mvn -f backend/mpaz-service/pom.xml clean package
mvn -f backend/mpaz-service/pom.xml spring-boot:run
curl.exe http://localhost:8080/api/health
```

El servicio inicia en el propio equipo y `/api/health` debe devolver `UP`. Usa las cuentas ficticias indicadas en el README. Spring Boot comprueba sus permisos por rol, curso y trabajo.

| Destino | Configuración de Android |
|---|---|
| Emulador | El valor predeterminado es `http://10.0.2.2:8080/`. |
| Teléfono con USB | Ejecutar `adb -d reverse tcp:8080 tcp:8080` y compilar con `-PmpazBaseUrl=http://127.0.0.1:8080/`. |
| Servidor de pruebas | Compilar con `-PmpazBaseUrl=https://servidor-de-pruebas/`. El servidor debe proporcionar HTTPS válido. |

La propiedad cambia la dirección del servicio propio. JSONPlaceholder mantiene su dirección HTTPS independiente.

## Recorrido remoto

1. El docente crea un trabajo en uno de sus cursos.
2. El estudiante del curso lo abre desde **Trabajos → Abrir trabajos en la nube** y envía una respuesta.
3. El docente guarda una corrección provisional o publica la nota y el comentario.
4. El estudiante consulta la evaluación publicada en el mismo trabajo.

El servidor conserva las entregas y las evaluaciones publicadas. Puede editarse la etiqueta de un trabajo con entregas. Si se intenta eliminarlo, el servidor devuelve 409 con un mensaje que explica por qué. La caché de Android conserva listados para consultar sin conexión. Las operaciones de entrega y evaluación se realizan en línea.

`DataInitializer` agrega contenido ficticio a una base nueva. Al abrir datos antiguos, reasigna al docente las filas que quedaron con la combinación fija de curso y propietario que enviaba el formulario anterior. Conserva sus IDs y entregas. Consulta los [endpoints](ENDPOINTS.md) y la [verificación](VERIFICACION.md).
