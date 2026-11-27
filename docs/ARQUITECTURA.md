# Arquitectura de Explora Marcela Paz

La aplicación Android usa Jetpack Compose y MVVM. Tiene un flujo de aprendizaje local y un flujo de trabajos conectado al microservicio de demostración de EV4.

## 1. Alcance

- Aplicación Android para reforzar contenidos de Segundo Básico (7 u 8 años).
- Unidades, evaluaciones y trabajos locales en SQLite. Preferencia de lectura en DataStore.
- Trabajos en la nube, entregas y correcciones remotas en Spring Boot con H2.
- Contenido de demostración original. Los objetivos son descriptivos y deben validarse con el docente.
- Cuentas, imágenes y datos ficticios para la demostración.

## 2. Roles

| Rol | Puede hacer | No puede hacer |
|---|---|---|
| Estudiante | Ver sus unidades, practicar, rendir pruebas y consultar sus resultados. Entregar trabajos de su curso y consultar evaluaciones publicadas. | Ver informes pedagógicos, cambiar su imagen o administrar contenidos. |
| Docente | Gestionar asignaciones, informes, imágenes ficticias y trabajos de sus cursos. Corregir entregas y publicar sus evaluaciones. | Crear unidades, publicar contenidos o modificar asignaturas. |
| UTP | Crear y editar borradores, agregar preguntas, cambiar estados, publicar o deshabilitar unidades y consultar el historial. | Ver informes pedagógicos de estudiantes. |

## 3. Navegación implementada

| Pantalla | Ruta | Rol | Archivo principal |
|---|---|---|---|
| Inicio de sesión | Sin sesión | Todos | `ui/screens/LoginScreen.kt` |
| Inicio del estudiante | `home` | Estudiante | `ui/HomeScreen.kt` |
| Asignaturas del estudiante | `subject` | Estudiante | `ui/HomeScreen.kt` (`SubjectUnitsScreen`) |
| Perfil propio | `profile` | Todos | `ui/screens/AccountProfileScreen.kt` |
| Detalle de unidad y contenido | `lesson` | Estudiante | `ui/screens/LearningScreens.kt` |
| Práctica | `practice` | Estudiante | `ui/screens/LearningScreens.kt` |
| Prueba final y revisión | `test` | Estudiante | `ui/screens/LearningScreens.kt` |
| Inicio del docente o UTP | `home` | Docente / UTP | `ui/screens/StaffScreens.kt` |
| Perfil y asignaciones del estudiante | `student` | Docente | `ui/screens/StaffScreens.kt` |
| Informe pedagógico | `report` | Docente | `ui/screens/StaffScreens.kt` |
| Imagen ficticia del estudiante | `photo` | Docente | `ui/screens/PhotoScreen.kt` |
| Editor de unidad y preguntas | `editor` | UTP | `ui/screens/StaffScreens.kt` |
| Historial de cambios | `audit` | UTP | `navigation/SchoolApp.kt` |
| Trabajos en la nube | `remote-works` y `remote-works/{workId}` | Docente / Estudiante | `ui/screens/RemoteWorksScreen.kt` |

La barra superior permite volver, cambiar el tamaño del texto con A+/A− y cerrar sesión. Las transiciones entre rutas usan un fundido breve.

## 4. Capas y responsabilidades

| Capa | Responsabilidad | Archivos |
|---|---|---|
| `model` | Datos, roles, estados y reglas de validación reutilizables. | `model/SchoolModels.kt` |
| `repository` | SQLite, archivos, preferencias, sesión compartida y acceso a las fuentes de datos. | `repository/*.kt` |
| `data/remote` | Contratos Retrofit y formatos de solicitudes y respuestas. | `data/remote/*.kt` |
| `viewmodel` | Coordina las acciones y publica datos, carga y errores con `StateFlow`. | `viewmodel/SchoolViewModel.kt`, `viewmodel/MpazViewModel.kt` |
| `navigation` | Rutas, barra superior y entradas según el rol. | `navigation/SchoolApp.kt` |
| `ui` | Pantallas, componentes y tema Material 3. | `ui/**` |

Una pantalla envía una acción al ViewModel. Este llama al repositorio y actualiza el estado que observa Compose. `SchoolSession` comparte la cuenta autenticada en memoria después de validar el login local. Para exportar un informe, la pantalla abre el selector de destino y el ViewModel pide a `ReportFileWriter` que escriba el TXT.

En el rol estudiante, la ruta `home` muestra las asignaturas y la ruta `subject` muestra las unidades de la asignatura elegida.

## 5. Base de datos local (SQLite versión 3)

| Tabla | Responsabilidad |
|---|---|
| `users` | Cuenta ficticia, rol, curso, docente asignado, sal/hash y ruta de imagen. |
| `lessons` | Unidad, asignatura como texto, objetivo, explicación, ejemplo, estado y autoría. |
| `questions` | Preguntas de práctica o prueba, tres alternativas, respuesta correcta, explicación y tipo. |
| `assignments` | Unidad asignada a un estudiante, fechas y máximo de intentos. |
| `practice` | Última respuesta de práctica por estudiante y pregunta. |
| `attempts` | Intentos de prueba con puntaje, total y fecha. |
| `test_answers` | Respuestas seleccionadas en cada intento. |
| `notes` | Observación del docente y su validación. |
| `audit` | Fecha, actor y acción de gestión UTP. |
| `school_work`, `work_students`, `work_submissions` | Trabajos locales por curso, destinatarios, respuestas y correcciones. |

### Relación con el diseño inicial

| Entidad del diseño inicial | Implementación en el MVP |
|---|---|
| Asignatura y Curso | Campos de texto en `lessons` y `users`. Las cuatro asignaturas son fijas. |
| Unidad | `lessons`. |
| Objetivo de aprendizaje | `lessons.objective` como descripción, sin código OA oficial. |
| Examen | Preguntas con `final_test = 1`, más `attempts` y `test_answers`. |
| Recurso | Audio en `res/raw`, ilustración vectorial, logo y ruta de imagen en `users.photo`. |
| Autonomía y Recurso_Estudiante | No se implementan como tablas: el progreso se obtiene de `practice` y `attempts`. |
| Informe pedagógico | Se construye desde `attempts`, `test_answers` y `notes`; no se duplica en otra tabla. |
| Curso y Estudiante_Curso | `users.course` y `users.teacher_id`; el MVP no administra cursos ni altas. |

El trabajo remoto se guarda en H2. Retrofit conecta Android con el [backend](BACKEND.md) y la caché SQLite conserva el último listado disponible por cuenta.

## 6. Reglas de negocio principales

- `UnitStatus` define las transiciones de UTP que usan el ViewModel y el repositorio.
- Antes de autorizar o publicar se exige al menos una pregunta de práctica y una de prueba.
- El docente solo asigna unidades `AUTORIZADO` o `PUBLICADO`.
- El estudiante solo ve unidades `PUBLICADO` que además le fueron asignadas.
- La prueba final se habilita cuando la práctica está completa; cada envío usa un intento.
- El intento y sus respuestas se guardan en una transacción.
- El informe es exclusivo del docente y no genera diagnósticos automáticos.
- La imagen solo la administra el docente y debe ser ficticia.
- `WorkRules` valida el plazo local para mostrar la disponibilidad y volver a comprobarla al guardar. El servidor decide la disponibilidad de las entregas remotas.

## 7. Recursos nativos utilizados

- Cámara y galería mediante contratos de actividad y `FileProvider`, solo para el docente.
- Audio local con `MediaPlayer` desde `res/raw`, sin micrófono ni internet.
- Descarga del informe con el selector de documentos del sistema (`CreateDocument`).

## 8. Fuera de alcance del MVP

- Sincronización de todas las unidades y datos locales entre dispositivos.
- CRUD de asignaturas, cursos o instituciones.
- Gestor UTP de audios e imágenes por unidad.
- Informe consolidado por curso u objetivo más allá del detalle por estudiante y unidad.
- Diagnósticos automáticos y datos reales de estudiantes.

## 9. Trazabilidad con la rúbrica

| Indicador | Implementación principal |
|---|---|
| IE 2.1.1 Interfaz y navegación | `SchoolApp`, `HomeScreen`, `LearningScreens`, `StaffScreens`, `Page`. |
| IE 2.1.2 Formularios y validación visual | `Field`, `LoginScreen`, `SchoolComponents`, `StaffScreens`. |
| IE 2.2.1 Lógica desacoplada | `FormRules`, `SchoolViewModel`, `SchoolRepository`. |
| IE 2.2.2 Animaciones | `AnimatedVisibility`, `animateColorAsState`, transiciones del `NavHost`. |
| IE 2.3.1 Modularidad y persistencia | Carpetas por capa, `SchoolDatabase`, SQLite, `ReadingPreferences`. |
| IE 2.3.2 GitHub y Trello | Repositorio público, commits por avance y tablero de planificación. |
| IE 2.4.1 Recursos nativos | `PhotoScreen`, `MediaFiles`, `AudioHelp`, descarga de informe. |
