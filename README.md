# Explora Marcela Paz

Prototipo académico Android para DSY1105, Duoc UC, basado en el caso MPAZ PRO 2.º de la Escuela Escritora Marcela Paz. La identidad visual implementada se llama Explora Marcela Paz. Apoya el refuerzo de contenidos de Segundo Básico (7 u 8 años). No es un sistema escolar de producción.

**Equipo 5:** Daniel Marcelo Chacana Carroza y Tomás Ignacio Rodríguez Moreno. Usuarios Git del equipo: NQDESTROYER y Croix77.

## Entrega

Este [repositorio público](https://github.com/Croix77/AppDAM) contiene el código Android, el [microservicio](backend/mpaz-service/), el [APK de demostración firmado](app/release/app-ev4-demo-release.apk) y la [verificación de su firma](docs/evidencias/firma/ev4-demo.txt). La [lista de entrega](docs/ENTREGA.md) distingue las evidencias disponibles de las que debe aportar el equipo.

Los commits de la [app](https://github.com/Croix77/AppDAM/commits/main/app/) y del [backend](https://github.com/Croix77/AppDAM/commits/main/backend/) muestran la autoría registrada por Git. La [planificación](docs/PLANIFICACION.md) y el [CSV para Trello](docs/trello_import.csv) son material preparatorio; falta adjuntar una captura del tablero real con tareas y responsables. La llave privada `.jks` existe fuera del repositorio y debe entregarse al docente por un canal privado acordado con él. No se publican la llave ni sus contraseñas en GitHub.

### Servicios y endpoints

| Servicio | Endpoints usados o implementados | Estado en la app |
|---|---|---|
| Microservicio propio `mpaz-service` (Spring Boot + H2) | `GET /api/health`; `GET/POST/PUT/DELETE /api/works`; `GET/POST/PUT /api/submissions`; `GET/POST /api/photos`. | Trabajos y entregas accesibles por estudiante y docente; foto remota del estudiante administrada por el docente. |
| API externa JSONPlaceholder | `GET https://jsonplaceholder.typicode.com/posts` y `GET /posts/{id}`. | Cliente Retrofit implementado; su pantalla se retiró temporalmente de la navegación. No se presenta como función disponible en esta entrega. |

Los métodos y permisos exactos están en [Endpoints](docs/ENDPOINTS.md). El microservicio corre en el PC y debe iniciarse para usar trabajos remotos; la API externa usa HTTPS.

## Ejecutar

1. Abrir la carpeta raíz en Android Studio y esperar la sincronización de Gradle.
2. Usar JDK 17, Android SDK 36 y el wrapper Gradle 8.13. AGP 8.13.2 y Kotlin 2.0.21 se conservan de la base que compila.
3. Crear un emulador Pixel 3a u otro Android compatible, arrancarlo y ejecutar `app`. Si no conecta, detenerlo y usar Cold Boot. Las guías no exigen un Pixel específico.
4. El mínimo de instalación se conserva en API 26. Para las prácticas de las guías 11-13 usar API 33 o superior. Verificar además en teléfono físico para la guía 13.
5. Para usar **Trabajos en la nube**, iniciar Spring Boot con `mvn -f backend/mpaz-service/pom.xml spring-boot:run`. El emulador se conecta a `http://10.0.2.2:8080/`. Para un teléfono con USB se puede usar `adb reverse tcp:8080 tcp:8080` y compilar con `-PmpazBaseUrl=http://127.0.0.1:8080/`. También se admite un servidor HTTPS configurado mediante esa propiedad. [Guía de ejecución](docs/BACKEND.md).

En PowerShell, si Java no está en PATH:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest jacocoTestReport
.\gradlew.bat connectedDebugAndroidTest -PmpazIsolatedTests=true
.\gradlew.bat lintDebug
```

El APK debug se genera en `app/build/outputs/apk/debug/app-debug.apk`. El [APK firmado de demostración](app/release/app-ev4-demo-release.apk) se instala aparte con el paquete `cl.duoc.m.ev4demo`. El APK de la entrega anterior sigue en `app/release/app-release.apk`. Para actualizar esa instalación, configura el almacén original del equipo fuera de Git. [Pasos de firma](docs/FIRMA_APK.md).

Las pruebas con `mpazIsolatedTests=true` utilizan el paquete `cl.duoc.m.validation`, separado de la instalación habitual, para proteger el progreso guardado por el usuario. Después de probar, ejecutar `assembleDebug` sin ese parámetro antes de distribuir el APK normal.

## Cuentas ficticias

| Rol | Usuario | Clave |
|---|---|---|
| Estudiante | estudiante | Aprendo123 |
| Estudiante | luna | Aprendo123 |
| Estudiante (2.º Básico B) | mateo | Aprendo123 |
| Docente | docente | Profe123 |
| UTP | utp | Utp12345 |

Estas credenciales son públicas únicamente para la demostración. No usar nombres, fotos, RUT ni claves reales de alumnos. Las cuentas se crean en SQLite al instalar/iniciar la aplicación por primera vez; no hay registro público para autoasignarse roles privilegiados.

## Funcionalidades

- Cursos separados en el panel docente: 2.º Básico A (Sol y Luna) y 2.º Básico B (Mateo).
- Trabajos por curso con instrucciones y fecha límite, borrador y entrega escrita del estudiante. El docente guarda una corrección provisional y publica una nota de 1,0 a 7,0 con comentario. El estudiante solo ve la evaluación publicada.
- EV4: en «Trabajos en la nube», el docente crea trabajos en sus cursos, edita etiquetas y elimina trabajos sin entregas. Los estudiantes consultan y entregan los trabajos de su curso. El docente revisa y publica la nota y el comentario. Spring Boot comprueba cuenta, rol y curso antes de operar.
- EV4: cliente Retrofit para JSONPlaceholder conservado en el código; su pantalla no aparece en la navegación actual.
- EV4: permiso de cámara en tiempo de ejecución, selector del sistema para galería, `FileProvider` para la captura e Internet declarado en el manifiesto.
- EV4: `NavigationBar` inferior por rol (estudiante, docente y UTP). Los trabajos remotos se abren desde “Mis trabajos” o desde la sección “Trabajos” de un curso docente.

- Login con validaciones por campo, contraseña oculta y navegación por rol.
- Mi perfil para estudiante, docente y UTP: datos ficticios de la cuenta, curso o área de trabajo, imagen y ajustes de lectura/sesión. El estudiante consulta además su docente y asignaturas asignadas; no puede editar su foto ni abrir informes pedagógicos desde este perfil.
- Inicio con la identidad Explora Marcela Paz, logo de libro/camino/estrella, tarjeta ilustrada y cuatro accesos por asignatura. Contiene ocho unidades y 42 preguntas. Las unidades se muestran al abrir su asignatura; la tarjeta principal permite continuar una unidad real.
- Nuevas prácticas: ordenar hechos de un relato, escribir resultados numéricos, secuenciar una experiencia científica e interpretar un plano de comunidad. Las pruebas finales usan selección de alternativas.
- Explicaciones y ejemplos originales, ilustración vectorial propia e instrucciones de audio empaquetadas. Los objetivos son descripciones de demostración, no códigos OA oficiales certificados.
- Práctica con retroalimentación, progreso SQLite y prueba final habilitada al completar correctamente la práctica.
- Actividades y pruebas muestran su posición (por ejemplo, 1 de 3) y el número completado/respondido. Al terminar se abre una confirmación con el avance guardado. El resultado del examen distingue preguntas respondidas de respuestas correctas y puede consultarse de nuevo sin gastar intentos.
- Botón superior Volver con texto y acciones Volver a la unidad al finalizar.
- Disponibilidad e intentos configurables por docente. Cada envío completo consume un intento; salir sin enviar no lo consume. Transacción SQLite para guardar intento y respuestas conjuntamente.
- Estudiante ve sus propios resultados, sin informes pedagógicos ni edición de imágenes.
- Docente administra sus estudiantes, asigna unidades autorizadas, consulta informes por objetivo/unidad, guarda y valida observaciones y descarga un informe TXT.
- Docente toma o selecciona una imagen ficticia, la revisa y confirma antes de asociarla a un estudiante. Se conserva una copia privada local. El estudiante solo la visualiza. Restauración de avatar predeterminado.
- UTP crea/edita borradores, agrega preguntas, revisa, autoriza, publica y deshabilita unidades; historial de acciones. Las preguntas guardadas se conservan para no alterar respuestas históricas.
- Diseño compacto/medio/expandido con Window Size Classes: una/dos/tres columnas en inicio y contenido con ancho máximo. Formularios desplazables. A+/A− cambia el tamaño de texto y lo conserva con DataStore.
- Transiciones suaves entre destinos y animación de visibilidad/color para respuestas y estados de carga reales.

## Estructura y material de referencia

```
app/src/main/java/cl/duoc/m/
  data/remote/   Retrofit, DTOs y servicios MPAZ/JSONPlaceholder
  model/         datos y reglas de validación
  repository/    SQLite, caché remota, archivos, sesión y preferencias
  viewmodel/     SchoolViewModel, MpazViewModel, estado y eventos
  navigation/    rutas, NavigationBar y entradas por rol
  ui/            inicio, componentes, pantallas y tema Material 3
backend/mpaz-service/
  Spring Boot 3.3.5 + H2 con /api/works, /api/submissions y /api/health
```

Las guías cubren componentes Compose, diseño adaptable, formularios, MVVM, cámara y galería. Para EV4, la Guía 14 orienta el consumo de Retrofit y la Guía 15 orienta las pruebas de lógica e interfaz. La autenticación de demostración, la caché y la medición con JaCoCo se describen en [la guía complementaria](docs/GUIA_COMPLEMENTARIA.md).

Consultar [Trabajos y cursos](docs/TRABAJOS_Y_CURSOS.md) para el recorrido nuevo, los límites de entrega y la migración SQLite v3. Consultar [Backend EV4](docs/BACKEND.md), [Endpoints](docs/ENDPOINTS.md), [Verificación EV4](docs/VERIFICACION.md) y [Guion de defensa](docs/DEFENSA.md).

Leer también [el recorrido de demostración](docs/RECORRIDO_DEMOSTRACION.md) y [la matriz de requisitos](docs/REQUISITOS.md).

## Datos, materiales y alcance

Todos los registros semilla son ficticios. Relato, ejercicios e ilustración `learning_garden.xml` son originales para este prototipo. El logo y la ilustración de inicio corresponden al boceto aprobado; los iconos de asignatura son recursos vectoriales originales. El recurso de meme anterior fue retirado. Los recursos y su preparación están descritos en [Identidad Explora](docs/IDENTIDAD_EXPLORA.md). El audio reproduce instrucciones originales, sin servicios externos ni grabaciones personales.

Las unidades, informes y trabajos locales se conservan en SQLite. La sección remota tiene sus propios trabajos y entregas en H2. La caché de Android muestra la última lista disponible de la cuenta con acceso. Las nuevas entregas y correcciones remotas requieren conexión.

El backend usa cuentas ficticias preconfiguradas para la demostración. Valida sus credenciales y permisos por rol y curso. Usa HTTPS para conectarlo fuera del entorno local. El alta de instituciones, cursos y usuarios requeriría un sistema de cuentas propio.

## Equipo y evidencias

La [planificación](docs/PLANIFICACION.md) y las [tarjetas importables](docs/trello_import.csv) sirven para organizar el trabajo. Aún falta incorporar una captura auténtica del tablero y comprobar sus responsables efectivos. El equipo comparte el acceso a Trello y entrega la llave privada por el canal que acuerde con el docente.

Consulta [verificación](docs/VERIFICACION.md) para ver los resultados de la revisión y [firma](docs/FIRMA_APK.md) para preparar una actualización firmada. Antes de publicar.

APK firmado y llave generada

Se realizó la generación del APK en modalidad release y su firma digital mediante un almacén de claves Java KeyStore (.jks). Como evidencia, se presentan los archivos app-ev4-demo-release.apk y mpaz-ev4-demostracion.jks, correspondientes al proceso de compilación y firma de la aplicación Explora Marcela Paz.
