# Endpoints EV4

Base local: `http://localhost:8080/` en el equipo y `http://10.0.2.2:8080/` en el emulador. Todas las respuestas son JSON. `GET /api/health` es público y no requiere datos.

## Trabajos

| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| GET | `/api/works` | Lista ordenada por `dueDate` e `id`. | 200, array de `WorkResponse`. |
| GET | `/api/works/{id}` | Obtiene un trabajo. | 200 o 404. |
| POST | `/api/works` | Crea un trabajo validado. | 201, `WorkResponse`. |
| PUT | `/api/works/{id}` | Actualiza un trabajo existente. | 200 o 404. |
| DELETE | `/api/works/{id}` | Elimina un trabajo. | 204 o 404. |

`WorkRequest`:

```json
{
  "teacherId": 2,
  "course": "2° Básico A",
  "subject": "Lenguaje",
  "title": "Reseña de un cuento",
  "instructions": "Escribe una reseña breve.",
  "dueDate": "2026-12-04",
  "etiqueta": "demo"
}
```

`teacherId` y `dueDate` son obligatorios; `course`, `subject`, `title` e `instructions` no pueden estar vacíos y tienen límites de longitud; `etiqueta` puede omitirse y se guarda como cadena vacía.

## Entregas

| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| GET | `/api/submissions` | Lista todas; `?workId=1` filtra por trabajo. | 200, array de `SubmissionResponse`. |
| POST | `/api/submissions` | Crea una entrega; `submittedAt` lo asigna el servidor. | 201, `SubmissionResponse`. |
| PUT | `/api/submissions/{id}` | Actualiza una entrega existente. | 200 o 404. |

`SubmissionRequest`:

```json
{
  "workId": 1,
  "studentId": 3,
  "response": "El cuento muestra la imaginación.",
  "gradeTenths": 70,
  "feedback": "Buen resumen.",
  "published": true
}
```

`gradeTenths` usa décimos de nota: 10 a 70 equivale a 1,0 a 7,0. `published` controla que el estudiante vea la evaluación.

## Fotos

| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| GET | `/api/photos` | Lista los registros de fotos subidas. | 200, array de `PhotoResponse`. |
| POST | `/api/photos` | Recibe `studentId` como campo de texto y `file` como archivo multipart. | 201, `PhotoResponse`. |

`PhotoResponse`:

```json
{
  "id": 1,
  "studentId": 3,
  "fileName": "avatar.jpg",
  "uploadedAt": "2026-11-27T21:02:21Z"
}
```

El contenido binario se guarda en `./data/photos` o en la ruta configurada en `mpaz.photos.dir`. Los DTOs no exponen la ruta local del archivo.

## Salud

`GET /api/health` responde:

```json
{"status":"UP","service":"mpaz-service","timestamp":"2026-11-27T..."}
```

## Uso desde Android

`RetrofitInstance.mpazApi` usa `ApiConfig.MPAZ_BASE_URL`. `RemoteWorkRepository` envuelve `works`, `work`, `create`, `update`, `delete`, `submissions`, `uploadPhoto` y `health`. `SyncRepository.refresh()` escribe la respuesta en `RemoteWorkCache`; si falla la red, entrega la caché con `offline = true`. `PhotoScreen` envía eventos de permiso y subida a `MpazViewModel`, que usa `SyncRepository.uploadPhoto`. `ExternalApiRepository` consulta separadamente `https://jsonplaceholder.typicode.com/`.
