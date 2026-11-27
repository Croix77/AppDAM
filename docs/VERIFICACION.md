# Verificación del MVP

## Ajustes locales posteriores para la entrega

- El encabezado de inicio muestra el nombre de la sesión; “Perfil” se abre desde la barra inferior. El menú “Más” se retiró y los trabajos remotos siguen disponibles desde “Mis trabajos” y desde la sección “Trabajos” de un curso docente.
- Se recompilaron `assembleDebug`, `assembleDebugAndroidTest` y `assembleRelease` con estos cambios. Pasó la prueba instrumental específica del perfil y se comprobó en el Pixel 7 que la ruta de estudiante abre los trabajos servidos por Spring Boot. La prueba integral completa de nube no se volvió a ejecutar después del cambio de acceso.
- El APK de demostración actualizado tiene SHA-256 `2176C45DE5C3B055B6903CE578D379B103A12A270C6B84B9BA2BCDE61ED4073D`; `apksigner` verificó la firma v2. [Evidencia de firma](evidencias/firma/ev4-demo.txt). La captura solicitada del APK y `.jks` sigue pendiente.
- El [estado de entrega](ENTREGA.md) distingue las evidencias reales de Trello y de firma que todavía debe aportar el equipo.

## Organización MVVM y reglas de entrega (versión 1.2)

- Ambos ViewModels, eventos y estado quedaron en `viewmodel`. El login local inicia la sesión compartida y el cierre cancela las operaciones remotas de la cuenta.
- Las reglas compartidas cubren el día de vencimiento, un plazo expirado, una entrega previa y las transiciones válidas de UTP. En la nube, el servidor expone la disponibilidad y vuelve a aplicarla al guardar.
- `assembleDebug` y `lintDebug` correctos. **81 pruebas JVM** y **9 del backend** pasaron. JaCoCo sobre `model`, `repository`, `viewmodel` y `data/remote`: **92,39% de líneas (1227/1328)** y **66,64% de ramas (747/1121)**. El informe está en [reporte HTML](evidencias/cobertura/reporte-html.zip) y [XML](evidencias/cobertura/jacocoTestReport.xml).
- Pasaron **20 pruebas instrumentadas** en el emulador aislado, incluido el recorrido completo con Spring Boot: crear, editar, entregar y publicar la evaluación. Se verificaron también el cambio de estado de UTP y el flujo de trabajos locales.
- `assembleRelease -PmpazDemoRelease=true` produjo el [APK 1.2 de demostración](../app/release/app-ev4-demo-release.apk). `apksigner` confirmó la firma v2. [Resultado del verificador](evidencias/firma/ev4-demo.txt).

## Verificación anterior de EV4 (versión 1.1)

- Android debug y APK de pruebas compilados. `testDebugUnitTest` ejecutó **78 pruebas**, sin fallos. `lintDebug` terminó correctamente.
- JaCoCo registró **92,04% de líneas (1157/1257)** y **66,73% de ramas (682/1022)**.
- Maven ejecutó **9 pruebas** y produjo el JAR del microservicio. Se verificó el inicio con H2 persistente y `GET /api/health` con respuesta `UP`. Las pruebas verifican alcance por curso y rol, privacidad de correcciones provisionales, publicación y preservación de entregas ante un borrado rechazado.
- En el emulador aislado pasaron **19 pruebas de interfaz y recursos**, y **1 recorrido de nube** en una ejecución separada tras ajustar las esperas del test. El docente creó un trabajo y editó su etiqueta. Un alumno del otro curso no lo vio. El alumno del curso lo entregó y pudo leer la nota 6,5 y el comentario después de que el docente los publicara. El recorrido usa el servidor Spring Boot real con una base H2 desechable.
- `assembleRelease -PmpazDemoRelease=true` produjo la versión 1.1 de demostración (`cl.duoc.m.ev4demo`). `apksigner` verificó la firma v2.
- Quedan por acreditar con el equipo el tablero de Trello, la entrega en AVA y el comportamiento en un teléfono físico. La actualización del APK de la entrega anterior necesita la llave original.

Para repetir el recorrido, ejecutar el JAR con `--server.port=18089 --spring.datasource.url=jdbc:h2:mem:ev4ui` y usar `connectedDebugAndroidTest -PmpazIsolatedTests=true -PmpazBaseUrl=http://10.0.2.2:18089/ -Pandroid.testInstrumentationRunnerArguments.mpazCloud=true`. El test comprueba el identificador aislado y la URL de prueba antes de guardar datos.

## Resultados históricos de EV4 antes de la corrección (27 de noviembre de 2026)

- `assembleRelease` y `signingReport`: correctos. La variante release usa el keystore local `app/release/mpaz-demo-release.jks` (no versionado), alias `mpaz-demo`, certificado SHA-256 `00:C9:62:0E:3F:38:24:BC:F0:6C:A4:34:B4:D7:18:B9:B6:15:A7:E3:6C:54:B2:9B:DC:93:8D:02:CF:EA:A9:24`, válido hasta el 14 de abril de 2054.
- `apksigner verify --verbose --print-certs app/release/app-release.apk`: `Verifies`, esquema v2. SHA-256 del APK: `E3EBC8DC60F1D866F1714B65FFCE5304007D99C98EA012EE3274485B4E2C23CC`.
- `testDebugUnitTest`: 59 pruebas correctas, 0 fallos. Incluye `MpazViewModelTest`, `PermissionFlowTest`, `NavigationBarTest`, `ApiScreenTest`, `RemoteWorkRepositoryTest` con MockWebServer, `SyncRepositoryTest`, `RemoteWorkRulesTest`, `RemoteWorkCacheTest` con Robolectric, `ExternalApiRepositoryTest`, `RetrofitInstanceTest` y `MpazViewModelFactoryTest`.
- JaCoCo en el commit `d764701`, con el filtro anterior para el núcleo EV4: línea 96,11% (395/411), rama 85,23% (127/149), instrucción 91,11% (3156/3464).
- `connectedDebugAndroidTest -PmpazIsolatedTests=true`: 30 pruebas correctas en emulador `Medium_Phone_API_37.0`, paquete aislado `cl.duoc.m.validation`. No se modificaron los datos de la instalación habitual.
- `mvn test` en `backend/mpaz-service`: 5 pruebas correctas, 0 fallos (`WorkControllerTest` 3, `SubmissionControllerTest` 1 y `PhotoControllerTest` 1); `BUILD SUCCESS`.
- `mvn package` + ejecución real del jar + `curl http://localhost:8080/api/health`: respuesta `{"status":"UP","service":"mpaz-service",...}`.
- `lintDebug`, `assembleDebug` y `assembleRelease`: correctos, sin errores bloqueantes.
- El primer intento de instrumentación sin `-PmpazIsolatedTests=true` falló en 2 pruebas de `WorkFlowTest` por la protección deliberada de datos; se repitió con el paquete aislado y pasó. Además, 2 recorridos buscaban el texto antiguo “Mi perfil” y se actualizaron a la pestaña inferior “Perfil”; un caso de validación se volvió a ejecutar y pasó con el estado limpio del paquete aislado.
- `RemoteWorkCache.saveAll` reemplaza la caché completa para reflejar altas y bajas del microservicio; `RemoteWorkRepository.update` y el botón “Editar etiqueta” de la pantalla remota demuestran el `PUT` desde la UI.
- `PhotoScreen` pide permisos con eventos de `MpazViewModel`, ofrece “Reintentar permiso” y sube la imagen al microservicio por Retrofit multipart a `/api/photos`.
- Evidencias copiadas en `docs/evidencias/cobertura/`, `docs/evidencias/firma/` y `docs/evidencias/trello/`.
- Pendiente: instalar el APK firmado en teléfono físico, completar Trello/AVA y publicar manualmente; no se hicieron push ni publicaciones.

## Validación ampliada más reciente

El 2 de noviembre de 2026 se aprobaron 24 pruebas de emulador en tamaño compacto y 11 recorridos de interfaz en tamaño expandido simulado. Se volvieron a ejecutar y aprobaron cinco pruebas unitarias; compilación debug, release y lint correctos. Esa validación documenta el APK release sin firmar de aquella corrida; la firma del APK de entrega se generó después y se documenta en [Firma del APK release](FIRMA_APK.md). Los recorridos, incidencias de las ejecuciones iniciales y límites están detallados en [Validación ampliada](VALIDACION_2026-11-02.md). Las comprobaciones históricas siguientes no sustituyen esos límites.

Fecha: 2 de noviembre de 2026. Entorno local: Windows, Android Studio JBR 21, SDK de compilación 36, emulador Pixel 3a x86_64 con API 37. El proyecto conserva minSdk 26 y targetSdk 36.

## Resultados comprobados

- `assembleDebug`: correcto.
- `testDebugUnitTest`: 4 pruebas correctas (incluye la prueba de plantilla).
- `connectedDebugAndroidTest`: 10 pruebas correctas en tamaño compacto, y 10 correctas con tamaño expandido simulado (1600 x 1200, densidad 160). Las dimensiones se restauraron al finalizar.
- Las 3 pruebas de interfaz también pasaron en tamaño medio simulado (1200 x 1600, densidad 240, ancho de 800 dp).
- `lintDebug`: correcto, sin errores bloqueantes. Conserva advertencias por versiones más recientes de herramientas/dependencias, recursos de plantilla sin uso, ubicación del logo y sugerencias de estilo. No se actualiza el entorno de forma innecesaria solo para silenciar esas advertencias.
- Login de estudiante, docente y UTP; práctica correcta/incorrecta, prueba enviada, revisión y acceso a gestión: comprobados mediante pruebas Compose.
- Persistencia al cerrar y reabrir la base, límite de intentos, validaciones, fechas, bloqueo por rol, publicación y deshabilitación: comprobados con SQLite real en una base de pruebas separada.
- Cámara del emulador: abrir, capturar, aceptar, ver vista previa y guardar copia JPEG privada: comprobado.
- Galería del emulador: abrir selector del sistema, seleccionar imagen de prueba, confirmar y guardar: comprobado.
- Cancelación de captura: regresa sin fallos y conserva la imagen guardada: comprobado.
- Capturas de inicio, unidad, prueba y paneles: inspeccionadas visualmente. No se usaron personas reales.

Las primeras ampliaciones de la prueba de UI fallaron por buscar el texto exacto de una alternativa sin su símbolo de selección. Se corrigió el selector y la sincronización con el guardado; la ejecución completa posterior terminó sin fallos. No se ocultan ni se convierten en aprobadas pruebas fallidas.

## Pendiente de comprobación por el equipo

- Cámara y galería en teléfono físico, como pide la guía 13. Probar además orientación de fotos y cancelaciones en ese dispositivo.
- Abrir el informe TXT desde una aplicación externa después de descargarlo; el texto generado y la autorización docente sí se comprobaron en el repositorio.
- Escuchar y validar el audio con altavoces del dispositivo objetivo. La reproducción usa un WAV local; no se verificó audibilidad desde el equipo anfitrión.
- Validación pedagógica de objetivos y materiales, aceptación de cámara/galería como adaptación del caso, integrantes/número de equipo y evidencias reales de Trello.
- Instalar y probar el APK release firmado en un teléfono físico.

Antes de EV4 la aplicación no implementaba sincronización remota ni backend; la sección EV4 documenta el microservicio y la caché añadidos. Las pruebas no certifican seguridad de producción ni equivalencia completa con el sistema institucional descrito como evolución del caso.

## Ampliación de actividades por asignatura

- Ocho unidades y 42 preguntas totales; cuatro unidades nuevas con 14 prácticas y 12 preguntas de prueba.
- Cinco pruebas unitarias aprobadas, incluyendo validación numérica y orden de pasos.
- Doce pruebas en emulador aprobadas, incluyendo escritura de resultado numérico, orden de un relato y migración real desde el esquema SQLite v1 sin perder respuestas/intent os.
- Compilación y lint correctos. Las comprobaciones anteriores de tamaños y recursos nativos corresponden a la entrega base; la ampliación se ejecutó en el tamaño compacto del mismo Pixel 3a.

## Indicadores y finalización

- Doce pruebas de emulador y cinco unitarias correctas; después se ampliaron y aprobaron las cuatro pruebas de interfaz con la finalización de los cuatro retos numéricos.
- Se comprobó la posición de cada pregunta, cierre de práctica, cierre de prueba, diferencia entre respondidas/acertadas, consulta del resultado anterior y nuevo intento con elecciones vacías.
- La primera ejecución detectó un fallo de presentación al reiniciar el desplazamiento de una pregunta. Se eliminó ese reinicio imperativo y cada pregunta crea su área de contenido con key; el recorrido completo posterior terminó correctamente.
- La prueba de contexto se adaptó al identificador separado de validación. Las pruebas automáticas se ejecutaron con mpazIsolatedTests=true; no se desinstaló la aplicación habitual del usuario.
- Se compararon intentos, respuestas de práctica y respuestas del examen de la instalación habitual antes/después de verificar: idénticos. El intento del usuario se conservó.
- No se cambió el esquema SQLite ni el contenido de las preguntas en esta modificación.

## Identidad Explora Marcela Paz

- Compilación, cinco pruebas unitarias, doce pruebas de emulador y lint correctos al aplicar el boceto.
- Se añadió una prueba de controles del avatar (aumentar/reducir texto y salir). Las cinco pruebas de interfaz pasaron en teléfono y en ancho expandido simulado.
- Se inspeccionó una captura real del inicio con el nuevo logo, ilustración, textos interactivos y cuatro asignaturas; no se usa el boceto como una pantalla falsa.
- El nombre visible, icono, acceso, audio e informes utilizan Explora Marcela Paz. Se conserva el applicationId y el esquema SQLite para actualizar la instalación habitual sin borrar los datos.
- Las pruebas se ejecutaron en cl.duoc.m.validation; no reemplazaron la instalación que contiene el examen del usuario.
- Después de instalar el APK normal actualizado, se compararon las tablas de práctica, intentos y respuestas con la copia previa: idénticas. El examen del usuario se conservó y se abrió el nuevo inicio en la instalación habitual.

## Perfiles propios

- Catorce pruebas de emulador, cinco unitarias y lint correctos.
- Se verificó el perfil de estudiante (curso, docente, ID ficticio y restricciones), docente (cuenta propia aun tras seleccionar un alumno) y UTP (área pedagógica).
- Se comprobaron los ajustes de texto y la salida de sesión desde la nueva pantalla de perfil.
- Los perfiles son de consulta; no modifican las cuentas ni agregan tablas SQLite. Las pruebas continuaron usando el identificador aislado de validación.
- Tras actualizar la instalación habitual se abrió Mi perfil del estudiante y se compararon sus registros de aprendizaje con la copia anterior: respuestas e intentos conservados.

## Login y simplificación de textos

Se rediseñó el acceso con los recursos existentes y se redujeron los avisos repetidos en perfiles, actividades y paneles. La batería de 24 pruebas pasó durante la modificación; tras compactar la presentación se repitieron correctamente el login y el recorrido de práctica/prueba (dos pruebas), y después el login en tamaño expandido (una prueba). El ajuste final de la ilustración se inspeccionó en una captura real del login compacto y en la captura expandida. Compilación debug y lint finales correctos.

Se instaló el APK normal con actualización conservando datos. La huella SHA-256 de la base habitual antes y después coincidió. Se restauró el tamaño del emulador y se dejó abierto el nuevo login. No se agregaron dependencias ni se cambió el esquema SQLite.

## Trabajos y cursos

Ampliación del 2 de noviembre de 2026 (fecha de Chile): SQLite v3, cursos separados, trabajos asignados a estudiantes del curso, borradores y entregas de texto, corrección provisional y publicación de nota/comentario.

- Treinta pruebas de emulador aprobadas en la primera batería completa, incluidas cuatro de WorkRepository y dos recorridos de WorkFlow.
- Ocho pruebas unitarias aprobadas: validación de notas, fecha, respuesta y publicación, además de las anteriores.
- Dos recorridos de trabajos aprobados en pantalla expandida simulada (1600 × 1200, densidad 160), restaurando después la configuración original.
- Tras ajustar colores, teclado y posición de la evaluación, se repitieron y aprobaron los trece recorridos de interfaz en teléfono (SchoolFlow y WorkFlow), las ocho pruebas unitarias y lint.
- La primera compilación detectó un import faltante de dp en StaffScreens; se corrigió antes de ejecutar las baterías. Las ejecuciones de pruebas de esta ampliación terminaron sin fallos.
- Se verificaron persistencia de borrador al cambiar de sesión, ocultamiento de la corrección provisional, publicación y consulta de nota 6,5, separación entre cursos y bloqueo de entregas ya enviadas.
- La migración desde esquema v2 se comprobó conservando respuestas de práctica, intento, respuestas de examen, observación y ruta de avatar. La prueba anterior desde v1 continuó aprobada.
- Se inspeccionaron capturas reales de cursos, creación, entregas, corrección docente y nota/comentario del estudiante.

No se incorporan archivos adjuntos ni sincronización. Las reglas, límites y relación con las guías están en TRABAJOS_Y_CURSOS.md.

Actualización de la instalación habitual: se abrió la cuenta docente y se comprobó la migración real a v3. integrity_check devolvió ok. Se compararon con la copia previa las filas completas de práctica, intentos, respuestas de examen, observaciones, unidades, preguntas, auditoría, usuarios anteriores y sus asignaciones: idénticas. La cuenta nueva de Mateo y sus asignaciones son las únicas incorporaciones a los datos de demostración anteriores. Se dejó abierto Mis cursos. No se copiaron los trabajos ni las notas de las pruebas a la instalación habitual.
