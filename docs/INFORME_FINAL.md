# Informe final — Parcial 4 y defensa Parcial 5

Este documento conserva una verificación histórica de EV4. Para el estado actual de la entrega, consultar [Entrega](ENTREGA.md), [Verificación](VERIFICACION.md) y el [README](../README.md).

Fecha: 27 de noviembre de 2026. Proyecto: `AppDAM`, Equipo 5, Daniel y Tomás. Repositorio local: `C:\Users\young\Desktop\appmoviles2\AppDAM`.

## 1. Alcance cumplido

El MVP original se conservó. La primera implementación de EV4 agregó `MpazViewModel`, `MpazUiState`, `MpazEvent`, repositorios remotos y `backend/mpaz-service`. La versión 1.2 reorganizó la sesión y algunas reglas entre `SchoolViewModel`, `MpazViewModel`, modelo y repositorios; consultar [Arquitectura](ARQUITECTURA.md).

- **MVVM:** estado expuesto con `StateFlow`, eventos de UI y ViewModelFactory con inyección de repositorios.
- **Microservicio propio:** Spring Boot 3.3.5, Java 17, JPA/H2, Validation, DTOs, entidades `Work`, `Submission` y `Photo`, repositorios, capa de servicio y controladores REST.
- **Persistencia y sincronización:** Retrofit contra el microservicio, caché SQLite de trabajos remotos, modo offline con aviso y reemplazo completo de la caché para reflejar altas y bajas.
- **CRUD demostrable en vivo:** la pantalla “Trabajos en la nube” permite crear, editar, borrar y actualizar desde servidor. El botón “Editar etiqueta” demuestra un `PUT` real desde la UI.
- **API externa:** cliente JSONPlaceholder y pantalla de listado/detalle implementados; la pantalla se retiró temporalmente de la navegación actual.
- **Permisos y cámara/galería:** `PhotoScreen` solicita permisos mediante eventos del ViewModel, permite reintentar y sube la imagen al microservicio por multipart.
- **NavigationBar inferior:** rutas por rol para estudiante, docente y UTP.
- **Reglas de dominio:** login, práctica, disponibilidad de la prueba, nota en décimos, estado de trabajo y nombre de archivo centralizados en `MpazDomainRules.kt`.
- **APK release:** firmado localmente con clave demo, verificado con `apksigner` y versionado en `app/release/`.

## 2. Verificación histórica de EV4 antes de la versión 1.2

| Comprobación | Resultado |
|---|---|
| `assembleDebug`, `assembleRelease`, `lintDebug`, `signingReport` | Correctos. |
| `:app:testDebugUnitTest` | 59 pruebas, 0 fallos. |
| `:app:connectedDebugAndroidTest -PmpazIsolatedTests=true` | 30 pruebas, 0 fallos, emulador `Medium_Phone_API_37.0`, paquete aislado `cl.duoc.m.validation`. |
| `jacocoTestReport` | Línea 96,11% (395/411), rama 85,23% (127/149), instrucción 91,11% (3156/3464) en el núcleo EV4. |
| `mvn test` en `backend/mpaz-service` | 5 pruebas, 0 fallos: `WorkControllerTest`, `SubmissionControllerTest`, `PhotoControllerTest`. |
| `mvn package` + jar en ejecución + `curl http://localhost:8080/api/health` | Respuesta `UP` de `mpaz-service`. |
| `apksigner verify --verbose --print-certs app/release/app-release.apk` | `Verifies`, esquema v2, un firmante RSA 2048. |
| SHA-256 del APK | `E3EBC8DC60F1D866F1714B65FFCE5304007D99C98EA012EE3274485B4E2C23CC`. |
| SHA-256 del certificado | `00:C9:62:0E:3F:38:24:BC:F0:6C:A4:34:B4:D7:18:B9:B6:15:A7:E3:6C:54:B2:9B:DC:93:8D:02:CF:EA:A9:24`. |

## 3. Evidencias

- Resumen y comandos: `docs/VERIFICACION.md`.
- Cobertura: `docs/evidencias/cobertura/jacocoTestReport.xml` e `index.html`.
- Firma actual: APK demo versionado en `app/release/app-ev4-demo-release.apk` y salida pública de `apksigner` en `docs/evidencias/firma/ev4-demo.txt`. La llave privada no está versionada.
- Endpoints y DTOs: `docs/ENDPOINTS.md`.
- Backend y pruebas: `docs/BACKEND.md`.
- Guion de defensa: `docs/DEFENSA.md`.
- Trello importable: `docs/trello_import.csv` y copia en `docs/evidencias/trello/`; aún falta evidencia del tablero real.
- Planificación: `docs/PLANIFICACION.md`.

## 4. Pendientes honestos

- Instalar el APK en un teléfono físico y probar cámara/galería reales contra el microservicio.
- Adjuntar una captura real del tablero Trello con responsables efectivos y del APK firmado junto al nombre del `.jks`.
- Entregar la llave privada y sus credenciales al docente por un canal privado acordado. La llave no está en Git.
- Aclarar con el docente si la API externa debe abrirse desde la interfaz durante la evaluación; hoy su pantalla no tiene acceso visible.

## 5. Conclusión

Los resultados de esta versión histórica se conservan como evidencia del proceso. La versión actual tiene pruebas y APK propios descritos en [Verificación](VERIFICACION.md). Trello, la captura de firma, la entrega privada de la llave, la prueba física y el acceso visible a la API externa requieren una decisión o evidencia adicional del equipo.
