# Estado de la entrega

Proyecto: **Explora Marcela Paz**, basado en MPAZ PRO 2.º. Equipo 5: Daniel Marcelo Chacana Carroza y Tomás Ignacio Rodríguez Moreno. Repositorio: <https://github.com/Croix77/AppDAM> (público).

| Requisito | Evidencia disponible | Estado |
|---|---|---|
| README: nombre, integrantes, funcionalidades y ejecución | [README](../README.md), [Backend](BACKEND.md) | Documentado. |
| README: API externa y microservicio | [Tabla de servicios](../README.md#servicios-y-endpoints), [detalle de endpoints](ENDPOINTS.md) | Documentado. La pantalla de la API externa está fuera de la navegación actual. |
| Código fuente Android y commits de cada integrante | [`app/`](../app/), [historial de la app](https://github.com/Croix77/AppDAM/commits/main/app/) | Disponible. Git registra commits de ambas cuentas; el historial no prueba por sí solo el reparto de cada tarea. |
| Código fuente del microservicio y commits de cada integrante | [`backend/mpaz-service/`](../backend/mpaz-service/), [historial del backend](https://github.com/Croix77/AppDAM/commits/main/backend/) | Disponible; hay commits de ambas cuentas en esta carpeta. |
| APK firmado | [APK demo 1.2](../app/release/app-ev4-demo-release.apk), [salida de `apksigner`](evidencias/firma/ev4-demo.txt) | Disponible. Paquete `cl.duoc.m.ev4demo`, firma v2. |
| Llave `.jks` y captura del APK/llave | El archivo privado `mpaz-ev4-demostracion.jks` se conserva fuera de Git. | **Pendiente de entrega privada y captura real** con nombres de archivo y resultado de verificación, sin mostrar contraseñas. |
| Trello con planificación distribuida | [Plan](PLANIFICACION.md) y [CSV para importar](trello_import.csv) | **Pendiente de evidencia real**: enlace/captura del tablero, miembros, tareas y responsables efectivos. El CSV no sustituye esa evidencia. |

## Antes de entregar al docente

1. Revisar el tablero Trello con los dos integrantes. Adjuntar una captura legible con listas, tarjetas, responsables y actividad real; acordar el acceso del docente.
2. Capturar el APK firmado, el nombre del archivo `.jks` y la salida de `apksigner verify` sin mostrar contraseñas. Entregar la llave y sus credenciales solo por un canal privado acordado con el docente. La llave no forma parte del repositorio público.
3. Acordar si el criterio de API externa exige una pantalla accesible durante la evaluación. El cliente JSONPlaceholder permanece implementado, pero su pantalla se retiró temporalmente a petición del equipo.
4. Probar el APK en el dispositivo físico elegido y registrar los resultados de cámara, galería y conexión al microservicio.

No atribuir a un integrante tareas que no haya realizado ni presentar el CSV como captura de Trello. Para repetir la firma, consultar [Firma del APK](FIRMA_APK.md).
