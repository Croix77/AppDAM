# Guion de defensa — Parcial 5

Duración objetivo: 15 minutos. Orden sugerido; se puede recortar la explicación teórica si el docente interrumpe, pero no omitir el cambio en vivo del minuto 8.

## Antes de empezar

- Tener el backend ejecutándose: `cd backend\mpaz-service; mvn spring-boot:run`.
- Tener el emulador con la app instalada y el microservicio accesible en `http://10.0.2.2:8080/`.
- Tener abiertos: esta guía, `docs/ENDPOINTS.md`, el reporte de cobertura y el APK firmado.
- Confirmar que no se hará push ni publicación remota durante la defensa.

## Minuto 0-1 — Presentación

“Equipo 5, Daniel y Tomás. Trabajamos sobre `AppDAM`. El MVP original quedó intacto y en EV4 agregamos un ViewModel nuevo, un microservicio, integración con Retrofit, caché offline, API externa, permisos, NavigationBar inferior, pruebas y APK firmado. `SchoolViewModel` no se modificó; toda lógica nueva quedó en `MpazViewModel`.”

## Minuto 1-3 — MVVM y estado

Mostrar `mvvm/viewmodel/MpazViewModel.kt`, `mvvm/state/MpazUiState.kt` y `mvvm/event/MpazEvent.kt`.

- La UI observa `StateFlow<MpazUiState>`: lista remota, cargando, error, modo offline, publicaciones externas y permisos.
- La UI envía eventos: `LoadRemoteWorks`, `CreateRemoteWork`, `DeleteRemoteWork`, `LoadPosts`, `PermissionResult`.
- Los repositorios hacen E/S; el ViewModel no conoce Compose.
- El ViewModelFactory inyecta repositorios. Es el patrón MVVM de la guía 11 aplicado a las funciones nuevas sin tocar el ViewModel histórico.

## Minuto 3-5 — Microservicio

Mostrar `backend/mpaz-service`.

- Spring Boot 3.3.5, Java 17, JPA, H2 y Validation.
- Entidades `Work`, `Submission` y `Photo`; repositorios JpaRepository; capa de servicio `WorkService`, `SubmissionService` y `PhotoService`; controladores `WorkController`, `SubmissionController` y `PhotoController`.
- `Work` incluye id, `teacherId`, curso, asignatura, título, instrucciones, `dueDate` y `etiqueta`.
- `Submission` referencia a `Work`, guarda respuesta, fecha, nota en décimos, feedback y `published`.
- `Photo` guarda `studentId`, nombre de archivo y fecha; el archivo se escribe en `./data/photos` o en la ruta de `mpaz.photos.dir`.
- Endpoints: `GET/POST/PUT/DELETE /api/works`, `GET/POST/PUT /api/submissions`, `GET/POST /api/photos`, `GET /api/health`.
- Datos semilla de `DataInitializer`; la tabla no se reinicia en cada arranque.
- Ejecutar en vivo si hace falta: `curl.exe http://localhost:8080/api/health`.

## Minuto 5-6 — API externa vs microservicio

Mostrar `ExternalApiRepository` y `ExternalPostsScreen`.

- El microservicio es propio, gestiona datos académicos y expone CRUD.
- JSONPlaceholder es externo, solo lectura, sirve para demostrar el consumo de una API pública con Retrofit.
- Ambas usan Retrofit, pero con instancias/DTO distintos; la pantalla “Recursos externos” no interfiere con los trabajos.
- Errores de red se reflejan en el estado y en un `Notice`, no en un crash.

## Minuto 6-7 — Persistencia local y remota

Mostrar `RemoteWorkRepository`, `RemoteWorkCache` y `SyncRepository`.

- `SyncRepository.refresh()` consulta `/api/works`, guarda en SQLite y entrega datos al ViewModel.
- Si falla la red, se entrega la caché con `offline = true` y la UI avisa “Sin conexión”.
- `RemoteWorkCache.saveAll` borra y reinserta la tabla, así que los borrados del servidor también desaparecen en el teléfono.
- El MVP local de cursos y colaboradores sigue en SQLite/DataStore; solo la parte EV4 se sincroniza.
- Para fotos, `PhotoScreen` manda eventos de permiso al ViewModel, ofrece “Reintentar permiso” y envía el archivo por multipart a `POST /api/photos`; el backend guarda el registro y el archivo.

## Minuto 7-8 — Pruebas en vivo

Ejecutar una prueba unitaria nueva y una del backend:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "cl.duoc.m.mvvm.MpazViewModelTest" --no-daemon
mvn -f backend\mpaz-service\pom.xml test -Dtest=WorkControllerTest,PhotoControllerTest
```

Explicar: las pruebas usan MockK/MockWebServer/Robolectric/MockMvc; validan eventos, permisos, reglas de dominio, errores, caché, CRUD y carga de fotos sin depender de la UI. El total verificado es 59 pruebas JVM, 30 instrumentadas y 5 del backend. La cobertura del núcleo EV4 es 96,11% de línea y 85,23% de rama, por encima del 80% pedido.

## Minuto 8-10 — Cambio en vivo de `etiqueta`

Este bloque es la evidencia clave de IE3.1.3 (40%).

1. En el emulador entrar a **Más → Trabajos en la nube** y pulsar **Actualizar desde servidor**.
2. Mostrar un trabajo con una etiqueta actual, por ejemplo `demo`.
3. En ese trabajo pulsar **Editar etiqueta**, escribir `defensa-vivo` y pulsar **Guardar etiqueta**. La UI envía `MpazEvent.UpdateRemoteWork` y el ViewModel llama a `SyncRepository.update` → `PUT /api/works/{id}`.
4. Verificar el mismo valor en el servidor con:

   ```powershell
   curl.exe 'http://localhost:8080/api/works/1'
   ```

5. Pulsar otra vez **Actualizar desde servidor** y mostrar en pantalla `Etiqueta: defensa-vivo`.
6. Explicar el recorrido completo: `RemoteWorksScreen` → `MpazEvent.UpdateRemoteWork` → `MpazViewModel` → `SyncRepository.update` → `RemoteWorkRepository.update` → `PUT /api/works/{id}` → `WorkService` → `Work` → `WorkResponse` → `RemoteWorkDto` → `RemoteWorkCache` → `MpazUiState.remoteWorks`.

Si el docente pide un cambio de código en vivo en lugar de un cambio de valor, cambiar el valor por defecto en `Work.java` o el texto del botón en `RemoteWorksScreen.kt`, ejecutar nuevamente `.\gradlew.bat :app:testDebugUnitTest --no-daemon` y repetir el recorrido. No tocar `SchoolViewModel`.

## Minuto 10-11 — APK firmado

Mostrar `app/release/app-release.apk` y `docs/FIRMA_APK.md`.

- `assembleRelease` usa `app/release/signing.demo.properties` por defecto.
- Alias `mpaz-demo`, keystore demo local `app/release/mpaz-demo-release.jks`, no versionado por seguridad.
- Verificado con `apksigner`: esquema v2 y un firmante.
- SHA-256 del APK: `E3EBC8DC60F1D866F1714B65FFCE5304007D99C98EA012EE3274485B4E2C23CC`.
- Para una publicación real se requiere una clave privada fuera de Git; la incluida es solo académica.

## Minuto 11-12 — GitHub y Trello

- Cambios locales verificados; no se crearon commits nuevos ni se hizo push por decisión del usuario.
- Trello local: `docs/trello_import.csv` y copia en `docs/evidencias/trello/` con tarjetas, autores y hashes.
- El enlace de invitación de Trello está en `README.md`; los apellidos, número de equipo y enlaces AVA deben completarse con datos reales del usuario; no inventarlos.
- Explicar que la colaboración queda documentada en tarjetas importables y que los commits con autoría real y la publicación manual están pendientes de autorización.

## Minuto 12-13 — Rúbrica y evidencia

| Parcial | Indicador | Peso | Evidencia |
|---|---|---:|---|
| 4 | IE3.1.1 | 15% | Flujos y NavigationBar; 30 tests instrumentados correctos. |
| 4 | IE3.1.2 | 15% | Microservicio, H2, CRUD, service layer, fotos y 5 tests MockMvc. |
| 4 | IE3.1.3 | 15% | Retrofit, CRUD remoto, caché y botones “Actualizar desde servidor” / “Editar etiqueta”. |
| 4 | IE3.1.4 | 15% | Pantalla “Recursos externos” con JSONPlaceholder y detalle por id. |
| 4 | IE3.2.1 | 15% | 59 tests JVM; cobertura 96,11% línea y 85,23% rama en núcleo EV4. |
| 4 | IE3.3.1 | 10% | APK firmado y `apksigner verify` correcto; evidencia en `docs/evidencias/firma/`. |
| 4 | IE3.3.2 | 15% | Trello importable y evidencia local; commits con autoría real y publicación pendientes por decisión del usuario. |
| 5 | IE3.1.1 | 12% | Demo en vivo de app, backend y CRUD. |
| 5 | IE3.1.2 | 12% | Explicación de entidades, endpoints y persistencia. |
| 5 | IE3.1.3 | 40% | Cambio en vivo de `etiqueta` en el minuto 8. |
| 5 | IE3.2.1 | 12% | Test JVM ejecutado en vivo. |
| 5 | IE3.2.2 | 8% | Justificación de cobertura, mocks y errores. |
| 5 | IE3.3.1 | 8% | Pasos de firma y hash del APK. |
| 5 | IE3.3.2 | 8% | Participación en GitHub/Trello local. |

## Minuto 13-15 — Cierre

“Queda pendiente la instalación en teléfono físico, completar apellidos/número de equipo y enlaces AVA, crear los commits con autoría real y publicar manualmente si se autoriza. El código local está verificado: build, lint, 59 tests JVM, 30 instrumentados, 5 del backend, cobertura, health real y firma. No se subió ni pusheó nada.”

Preparar respuestas cortas para: por qué no Room/Hilt, por qué la cobertura está enfocada al núcleo EV4, diferencia entre caché y base local original, y por qué el keystore demo no sirve para producción.
