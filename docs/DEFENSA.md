# Guion de defensa — Parcial 5

Duración objetivo: 15 minutos. Orden sugerido; se puede recortar la explicación teórica si el docente interrumpe, pero no omitir el cambio en vivo del minuto 8.

## Antes de empezar

- Tener el backend ejecutándose: `cd backend\mpaz-service; mvn spring-boot:run`.
- Tener el emulador con la app instalada y el microservicio accesible en `http://10.0.2.2:8080/`.
- Tener abiertos: esta guía, `docs/ENDPOINTS.md`, el reporte de cobertura y el APK firmado.
- Confirmar que no se hará push ni publicación remota durante la defensa.

## Minuto 0-1 — Presentación

“Equipo 5, Daniel y Tomás. Trabajamos sobre `AppDAM`. El módulo local sigue usando SQLite. Los trabajos en la nube usan Retrofit y Spring Boot, y completan el recorrido de creación, entrega y evaluación. El ViewModel de la nube administra sus datos y la interfaz observa su estado.”

## Minuto 1-3 — MVVM y estado

Mostrar `viewmodel/SchoolViewModel.kt`, `viewmodel/MpazViewModel.kt`, `viewmodel/MpazUiState.kt` y `viewmodel/MpazEvent.kt`.

- La UI observa `StateFlow<MpazUiState>`: lista remota, cargando, error, modo offline, publicaciones externas y permisos.
- La UI envía eventos: `LoadRemoteWorks`, `CreateRemoteWork`, `DeleteRemoteWork`, `LoadExternalPosts`, `PermissionResult`.
- Los repositorios hacen E/S; el ViewModel no conoce Compose.
- El ViewModelFactory inyecta repositorios. Es el patrón MVVM de la guía 11 aplicado a los trabajos en la nube.

## Minuto 3-5 — Microservicio

Mostrar `backend/mpaz-service`.

- Spring Boot 3.3.5, Java 17, JPA, H2 y Validation.
- Entidades `Work`, `Submission` y `Photo`; repositorios JpaRepository; capa de servicio `WorkService`, `SubmissionService` y `PhotoService`; controladores `WorkController`, `SubmissionController` y `PhotoController`.
- `Work` incluye id, `teacherId`, curso, asignatura, título, instrucciones, `dueDate` y `etiqueta`.
- `Submission` referencia a `Work`, guarda respuesta, fecha, nota en décimos, feedback y `published`.
- `Photo` guarda `studentId`, nombre de archivo y fecha; el archivo se escribe en `./data/photos` o en la ruta de `mpaz.photos.dir`.
- Endpoints: `GET/POST/PUT/DELETE /api/works`, `GET/POST/PUT /api/submissions`, `GET/POST /api/photos`, `GET /api/health`.
- Spring Boot valida las credenciales demo y limita acciones por rol, curso y propietario. Un trabajo con entregas se conserva y el intento de borrado devuelve 409. Los datos iniciales se cargan al crear la base.
- Ejecutar en vivo si hace falta: `curl.exe http://localhost:8080/api/health`.

## Minuto 5-6 — API externa vs microservicio

Mostrar `ExternalApiRepository` y `ExternalPostsScreen` en el código si el docente pregunta por la API externa. La pantalla se retiró temporalmente de la navegación a petición del equipo.

- El microservicio es propio, gestiona datos académicos y expone CRUD.
- JSONPlaceholder es externo, solo lectura, sirve para demostrar el consumo de una API pública con Retrofit.
- Ambas usan Retrofit, con instancias y DTO distintos. La API externa no forma parte del recorrido visible de la app en esta entrega.
- Errores de red se reflejan en el estado y en un `Notice`, no en un crash.

## Minuto 6-7 — Persistencia local y remota

Mostrar `RemoteWorkRepository`, `RemoteWorkCache` y `SyncRepository`.

- `SyncRepository.refresh()` consulta `/api/works`, guarda en SQLite y entrega datos al ViewModel.
- Si falla la red, se entrega la caché con `offline = true` y la UI avisa “Sin conexión”.
- Al actualizar la lista, SQLite reemplaza la copia de la cuenta. Las entregas y correcciones requieren conexión.
- El MVP local de cursos y colaboradores sigue en SQLite/DataStore; solo la parte EV4 se sincroniza.
- Para fotos, Android solicita permiso de cámara y el selector del sistema concede acceso a la imagen seleccionada. El docente confirma la imagen. La subida es independiente del avatar local y puede reintentarse si falla.

## Minuto 7-8 — Pruebas en vivo

Ejecutar una prueba unitaria nueva y una del backend:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "cl.duoc.m.viewmodel.MpazViewModelTest" --no-daemon
mvn -f backend\mpaz-service\pom.xml test -Dtest=WorkControllerTest,PhotoControllerTest
```

Explicar que hay pruebas de ViewModel, repositorios, interfaz y backend. Mostrar el informe actualizado de [verificación](VERIFICACION.md) y explicar las capas incluidas en JaCoCo.

## Minuto 8-10 — Cambio en vivo de `etiqueta`

Este bloque es la evidencia clave de IE3.1.3 (40%).

1. En el emulador entrar como estudiante a **Trabajos → Abrir trabajos en la nube**, o como docente a **Curso → Trabajos → Abrir trabajos en la nube**, y pulsar **Actualizar desde servidor**.
2. Mostrar un trabajo con una etiqueta actual, por ejemplo `demo`.
3. En ese trabajo pulsar **Editar etiqueta**, escribir `defensa-vivo` y pulsar **Guardar etiqueta**. La UI envía `MpazEvent.UpdateRemoteWork` y el ViewModel llama a `SyncRepository.update` → `PUT /api/works/{id}`.
4. Verificar el mismo valor en el servidor con:

   ```powershell
   curl.exe -u docente "http://localhost:8080/api/works/1"
   ```

5. Pulsar otra vez **Actualizar desde servidor** y mostrar en pantalla `Etiqueta: defensa-vivo`.
6. Explicar el recorrido completo: `RemoteWorksScreen` → `MpazEvent.UpdateRemoteWork` → `MpazViewModel` → `SyncRepository.update` → `RemoteWorkRepository.update` → `PUT /api/works/{id}` → `WorkService` → `Work` → `WorkResponse` → `RemoteWorkDto` → `RemoteWorkCache` → `MpazUiState.remoteWorks`.

Si el docente pide un cambio de código en vivo en lugar de un cambio de valor, cambiar el valor por defecto en `Work.java` o el texto del botón en `RemoteWorksScreen.kt`, ejecutar nuevamente `.\gradlew.bat :app:testDebugUnitTest --no-daemon` y repetir el recorrido.

## Minuto 10-11 — APK firmado

Mostrar el APK firmado utilizado en la demostración y su resultado con `apksigner verify`. Consultar [Firma](FIRMA_APK.md) para distinguir la versión anterior, la demostración y la actualización firmada con la llave original.

## Minuto 11-12 — GitHub y Trello

Mostrar commits con su autoría real y el tablero con tareas y responsables efectivos. El CSV de planificación sirve para organizar las tarjetas. Las capturas del tablero y la entrega de AVA se reúnen con el equipo.

## Minuto 12-13 — Rúbrica y evidencia

| Parcial | Indicador | Peso | Evidencia |
|---|---|---:|---|
| 4 | IE3.1.1 | 15% | Flujos y NavigationBar por rol. Resultados en Verificación. |
| 4 | IE3.1.2 | 15% | Microservicio Spring Boot, H2, permisos y pruebas MockMvc. |
| 4 | IE3.1.3 | 15% | Retrofit, CRUD remoto, caché y botones “Actualizar desde servidor” / “Editar etiqueta”. |
| 4 | IE3.1.4 | 15% | Cliente JSONPlaceholder y pantalla implementados en el código; acceso desde la UI pendiente si la rúbrica exige demostrarlo en la app. |
| 4 | IE3.2.1 | 15% | Pruebas JVM y cobertura medida sobre las capas de lógica local y remota. |
| 4 | IE3.3.1 | 10% | APK y comprobación de firma. Evidencia de la llave según el canal acordado con el docente. |
| 4 | IE3.3.2 | 15% | Historial Git, tablero y evidencia de participación real del equipo. |
| 5 | IE3.1.1 | 12% | Demo en vivo de app, backend y CRUD. |
| 5 | IE3.1.2 | 12% | Explicación de entidades, endpoints y persistencia. |
| 5 | IE3.1.3 | 40% | Cambio en vivo de `etiqueta` en el minuto 8. |
| 5 | IE3.2.1 | 12% | Test JVM ejecutado en vivo. |
| 5 | IE3.2.2 | 8% | Justificación de cobertura, mocks y errores. |
| 5 | IE3.3.1 | 8% | Pasos de firma y hash del APK. |
| 5 | IE3.3.2 | 8% | Participación en GitHub/Trello local. |

## Minuto 13-15 — Cierre

Presentar los resultados ejecutados en [Verificación](VERIFICACION.md) y señalar los puntos pendientes de [Entrega](ENTREGA.md), especialmente API externa visible, teléfono, Trello, captura de firma y entrega privada de la llave.

Preparar respuestas sobre el alcance de la cobertura, la diferencia entre la base local y la caché, y el uso de una llave separada para la demostración.
