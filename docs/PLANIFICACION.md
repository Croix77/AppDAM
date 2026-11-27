# Planificación del equipo 5

Proyecto: MPAZ PRO 2.º · DSY1105 · Duoc UC.

Integrantes:

- NQDESTROYER
- Croix77

Nombre sugerido del tablero: MPAZ PRO 2.º - Equipo 5. El equipo debe confirmar el enlace, sus miembros y el acceso del docente antes de presentar Trello como evidencia.

## Cómo mantener el Trello

1. Crear o verificar el tablero real con el nombre `MPAZ PRO 2.º - Equipo 5`.
2. Crear cuatro listas: `Por hacer`, `En progreso`, `En revisión` y `Hecho`.
3. Importar `docs/trello_import.csv`; sus tarjetas incluyen hashes y autoría Git verificable.
4. Agregar a los dos integrantes como miembros del tablero.
5. Compartir el enlace de acceso con el docente por el canal de la asignatura.
6. Mover las tarjetas a medida que avanza el trabajo. En cada una dejar un comentario con lo que se hizo y el enlace al commit.
7. No cambiar fechas ni participación para que el tablero se vea más completo. Es mejor que el historial sea real aunque empiece hoy.

Los responsables de la tabla son una propuesta para repartir la revisión y la defensa. Si el trabajo real no coincide, cambiar el nombre antes de usar el tablero como evidencia. Las tarjetas en `Hecho` son funciones que ya están en el repositorio; cada integrante agrega su comentario solo si participó en esa tarea.

## Tarjetas

| # | Tarjeta | Lista | Responsable sugerido | Qué debe quedar |
|---|---|---|---|---|
| 1 | Login y validaciones por campo | Hecho | Croix77 | Tres roles pueden entrar; los errores se ven bajo cada campo; la clave se puede mostrar u ocultar. |
| 2 | Navegación por rol | Hecho | NQDESTROYER | Estudiante, docente y UTP llegan solo a sus pantallas; la barra superior permite volver y cerrar sesión. |
| 3 | Base SQLite y migración v1 a v2 | Hecho | Croix77 | Se guardan usuarios, unidades, preguntas, intentos y respuestas; al actualizar no se pierden datos. |
| 4 | Cuatro asignaturas y ocho unidades | Hecho | NQDESTROYER | Lenguaje, Matemática, Ciencias y Historia tienen dos unidades y preguntas originales. |
| 5 | Práctica y prueba final | Hecho | Croix77 | La práctica da retroalimentación; la prueba se habilita al completar la práctica y descuenta intentos. |
| 6 | Asignaciones, fechas e intentos | Hecho | NQDESTROYER | El docente asigna unidades autorizadas o publicadas y controla fechas y máximo de intentos. |
| 7 | Informe y observaciones | Hecho | Croix77 | El docente ve resultados por unidad, guarda una observación, la valida y descarga un TXT. |
| 8 | Gestión UTP | Hecho | NQDESTROYER | UTP crea borradores, agrega preguntas, revisa, autoriza, publica, deshabilita y ve el historial. |
| 9 | Cámara, galería e imagen del estudiante | Hecho | Croix77 | El docente elige o toma una imagen ficticia, la confirma y el estudiante solo la ve. |
| 10 | Audio y descarga del informe | Hecho | NQDESTROYER | El audio local se reproduce y se detiene; el informe se guarda con el selector de documentos. |
| 11 | Accesibilidad y tamaños de pantalla | Hecho | Croix77 | A+/A− cambia el texto y se conserva; la interfaz se adapta a ancho compacto, medio y expandido. |
| 12 | Pruebas unitarias e instrumentadas | Hecho | NQDESTROYER | La verificación de la versión 1.2 registró 81 pruebas JVM, 20 instrumentadas y 9 del backend; cobertura de las capas seleccionadas: 92,39% de líneas y 66,64% de ramas. Consultar `docs/VERIFICACION.md` para el alcance y las comprobaciones posteriores. |
| 13 | README, arquitectura y Trello | En revisión | NQDESTROYER | README y arquitectura documentados. Falta adjuntar evidencia del tablero real y confirmar responsables. |
| 14 | Revisión de íconos y animaciones | Hecho | NQDESTROYER | Íconos Material en login y errores; transición suave entre pantallas; verificado al compilar. |
| 15 | Prueba en teléfono físico | Por hacer | Croix77 | Cámara, galería, audio y descarga probados en un teléfono real; registrar modelo y resultado. |
| 16 | Validar objetivos con el docente | Por hacer | NQDESTROYER | El docente revisa los objetivos descriptivos y confirma que sirven para la demostración. |
| 17 | APK release firmado | En revisión | NQDESTROYER | APK demo firmado en `app/release/app-ev4-demo-release.apk`; llave privada `mpaz-ev4-demostracion.jks` fuera de Git. Falta captura y entrega privada de la llave al docente. |
| 18 | Informe consolidado por curso | Por hacer | NQDESTROYER | Opcional. Agregar un resumen por curso u objetivo si alcanza el tiempo; no reemplaza el informe por estudiante. |
| 19 | Audios e imágenes por unidad para UTP | Por hacer | Croix77 | Opcional. Evaluar si se agrega un administrador simple; hoy solo existe el audio general y la imagen del estudiante. |

## Orden sugerido

1. Compartir el APK release firmado e instalarlo en un teléfono físico; registrar cámara, galería, audio y descarga (tarjeta 15).
2. Validar los objetivos y contenidos con el docente (tarjeta 16).
3. Confirmar que los integrantes estén en Trello y registrar allí actividad real con enlaces a commits.
4. Las tarjetas 18 y 19 son mejoras opcionales; no bloquean la entrega base.

## Evidencias que conviene guardar

- Captura del tablero con las listas y tarjetas.
- Captura real del APK firmado y del nombre del `.jks`, sin contraseñas.
- Comentarios con enlaces a commits de cada integrante.
- Capturas de la app en el emulador y en el teléfono físico.
- Resultado de `assembleDebug`, `testDebugUnitTest`, `connectedDebugAndroidTest` y `lintDebug`.
- Enlace al APK debug o al release si corresponde.
