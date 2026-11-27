# Firma del APK release

`app/release/app-release.apk` corresponde a la entrega anterior (versión 1.0). Su SHA-256 es `E3EBC8DC60F1D866F1714B65FFCE5304007D99C98EA012EE3274485B4E2C23CC`.

El [APK de demostración actualizado](../app/release/app-ev4-demo-release.apk) se instala como `cl.duoc.m.ev4demo`. Su firma y huella están en [la evidencia de verificación](evidencias/firma/ev4-demo.txt).

El APK de demostración actual tiene SHA-256 `2176C45DE5C3B055B6903CE578D379B103A12A270C6B84B9BA2BCDE61ED4073D` y está firmado con el archivo privado `mpaz-ev4-demostracion.jks`. El `.jks` y sus contraseñas no están en el repositorio público. La [captura exigida para la entrega](ENTREGA.md) aún debe obtenerla el equipo; el archivo de texto de verificación no sustituye esa captura.

Para actualizar una instalación de `cl.duoc.m` conservando sus datos se necesita la misma llave de la versión instalada. El equipo debe custodiar el archivo `.jks` y sus contraseñas fuera de Git y acordar con el docente el canal de entrega de la llave de demostración.

1. Crear un archivo `.properties` privado con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`. Para `storeFile`, usar la ruta absoluta con barras `/`.
2. Indicar la ruta en la variable `MPAZ_SIGNING_PROPERTIES`.
3. Ejecutar `.\gradlew.bat :app:assembleRelease`. El APK queda en `app/build/outputs/apk/release/`.
4. Ejecutar `apksigner verify --verbose --print-certs` sobre el APK nuevo y guardar el resultado junto con una captura real del APK y del nombre del archivo `.jks`, manteniendo las contraseñas fuera de la evidencia.

Para demostrar la corrección con otra llave, ejecutar `.\gradlew.bat :app:assembleRelease -PmpazDemoRelease=true`. Crea el paquete `cl.duoc.m.ev4demo`, instalable junto a la aplicación habitual. Para un teléfono por USB, añadir `-PmpazBaseUrl=http://127.0.0.1:8080/` y seguir las instrucciones del [backend](BACKEND.md).
