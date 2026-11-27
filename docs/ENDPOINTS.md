# Endpoints EV4

Base de desarrollo: `http://localhost:8080/` en el PC, `http://10.0.2.2:8080/` en el emulador. Retrofit utiliza las credenciales del usuario ficticio para enviar autenticación HTTP Basic al servicio propio.

| Método y ruta | Cuenta y operación | Respuesta |
|---|---|---|
| `GET /api/health` | Público. Comprueba que el servicio está operativo. | 200, `UP`. |
| `GET /api/works` | Docente: sus trabajos. Estudiante: trabajos de su curso. | 200, lista. |
| `GET /api/works/{id}` | Docente dueño o estudiante del curso. | 200, trabajo. |
| `POST /api/works` | Docente, con un curso a su cargo. | 201, trabajo. |
| `PUT /api/works/{id}` | Docente dueño. Con entregas, permite cambiar la etiqueta. | 200, trabajo actualizado. |
| `DELETE /api/works/{id}` | Docente dueño. | 204 al eliminar, 409 si hay entregas. |
| `GET /api/submissions?workId={id}` | Docente: entregas del trabajo. Estudiante: su entrega y la evaluación publicada. | 200, lista. |
| `POST /api/submissions` | Estudiante del curso, una entrega dentro del plazo. | 201, entrega. |
| `PUT /api/submissions/{id}` | Docente dueño. Guarda revisión o publica nota y comentario. | 200, entrega actualizada. |
| `GET /api/photos` | Docente, registros de sus alumnos. | 200, lista. |
| `POST /api/photos` | Docente asignado, archivo de imagen ficticia. | 201, registro. |

El servicio devuelve 401 si faltan credenciales válidas, 403 si la cuenta no tiene permiso, 400 para datos de entrada inválidos, 404 para un recurso inexistente y 409 para un conflicto de estado.

`WorkRequest` contiene `teacherId`, `course`, `subject`, `title`, `instructions`, `dueDate` (AAAA-MM-DD) y `etiqueta` opcional. El servidor verifica el docente autenticado y sus cursos.

La lista y el detalle de trabajos devuelven `canSubmit` y `submissionBlockReason` para la cuenta autenticada. Android consulta el detalle para habilitar la entrega. Spring Boot usa la misma regla antes de guardar, con el día de vencimiento incluido y una sola entrega por estudiante.

`SubmissionRequest` contiene `workId`, `studentId`, `response` y, en la revisión del docente, `gradeTenths`, `feedback` y `published`. La nota se guarda en décimos, por ejemplo 65 es 6,5. Publicar exige nota y comentario.

La foto usa multipart con `studentId` y `file`. La API externa usa `GET https://jsonplaceholder.typicode.com/posts` y `GET /posts/{id}`, con otra instancia de Retrofit que no envía las credenciales del servicio propio.
