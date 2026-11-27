# Firma del APK release

El APK de esta entrega se firma localmente con una clave demo del equipo. El keystore y el archivo de propiedades con contraseñas se mantienen fuera del repositorio por seguridad; el APK firmado sí se versiona para la entrega. Para una publicación real se debe reemplazar por una clave privada custodiada fuera de Git.

## Firma incluida en la entrega

- Keystore local, no versionado: `app/release/mpaz-demo-release.jks` (JKS, RSA 2048, 10000 días).
- Alias: `mpaz-demo`.
- Contraseñas demo: `MpazDemo2026!` (store y key), solo en el entorno local.
- Datos del certificado: `CN=Equipo 5, OU=DSY1105, O=MPAZ PRO, L=Santiago, ST=Region Metropolitana, C=CL`.
- Propiedades locales, no versionadas: `app/release/signing.demo.properties`.
- APK: `app/release/app-release.apk` (copia de `app/build/outputs/apk/release/app-release.apk`).
- SHA-256 del APK: `E3EBC8DC60F1D866F1714B65FFCE5304007D99C98EA012EE3274485B4E2C23CC`.

`app/build.gradle.kts` usa automáticamente `app/release/signing.demo.properties` cuando no hay una configuración externa válida. Por eso basta con:

```powershell
.\gradlew.bat assembleRelease signingReport
```

Verificación realizada:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\<version>\apksigner.bat" verify --verbose --print-certs app\release\app-release.apk
```

Resultado: `Verifies`, esquema v2, un firmante, RSA 2048. La huella SHA-256 del certificado es `00:C9:62:0E:3F:38:24:BC:F0:6C:A4:34:B4:D7:18:B9:B6:15:A7:E3:6C:54:B2:9B:DC:93:8D:02:CF:EA:A9:24`. El APK versionado está en `app/release/app-release.apk`; la copia de evidencia en `docs/evidencias/firma/` y el keystore permanecen solo en local.

## Configurar otra clave

1. Guardar el `.jks` o `.p12` fuera del repositorio.
2. Crear un `signing.properties` con:

   ```properties
   storeFile=C:/ruta/privada/release-key.jks
   storePassword=CONTRASENA_DEL_KEYSTORE
   keyAlias=ALIAS_DEL_EQUIPO
   keyPassword=CONTRASENA_DE_LA_CLAVE
   ```

3. Compilar con:

   ```powershell
   $env:MPAZ_SIGNING_PROPERTIES = 'C:\ruta\privada\signing.properties'
   .\gradlew.bat assembleRelease
   ```

También se puede definir `mpaz.signingProperties` en `local.properties`, que está excluido de Git. Las actualizaciones futuras deben usar la misma clave que el APK instalado.

Falta instalar y probar el APK en un teléfono físico antes de la presentación final.
