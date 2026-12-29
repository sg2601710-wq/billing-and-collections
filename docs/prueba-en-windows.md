# Sistema de Facturación · Prueba en Windows

Comprueba en la PC de uso lo que solo se probó en Linux (decisión [008](arquitectura/decisiones/008-versiones-y-configuracion-de-sqlite.md)). El instalador con Java incluido llega en la etapa 9, así que para esta prueba hay que instalar Java.

## 1. Armar el archivo

En la computadora de desarrollo, desde la carpeta del proyecto:

```bash
(cd frontend && npx ng build)
(cd backend && ./mvnw clean package -Pinstalable)
```

Corre todas las pruebas y, si pasan, deja `backend/target/backend-0.0.1-SNAPSHOT.jar` con la aplicación Angular incluida. Hay que copiarlo a una carpeta de la PC de uso, por ejemplo `C:\prueba`.

## 2. Preparar la PC

- [ ] Anotar la versión: tecla Windows + R, escribir `winver` y aceptar. Se necesita Windows 10 u 11 de 64 bits.
- [ ] Comprobar que OneDrive tenga la sesión iniciada y esté sincronizando.
- [ ] Instalar Java 25 de 64 bits, por ejemplo Eclipse Temurin.

- [ ] Poner el nombre y la firma reales, que no están en el repositorio. En `%LOCALAPPDATA%\SistemaFacturacion` (crear la carpeta si no existe) guardar la imagen como `firma.jpg` y, con el Bloc de notas, este texto como `configuracion.yaml`. Sin esto, los correos y los reportes salen con los datos de ejemplo:

  ```yaml
  facturacion:
    nombre-remitente: NOMBRE Y APELLIDO
    firma: file:${facturacion.carpeta-datos}/firma.jpg
  ```

## 3. Probar

En PowerShell, dentro de `C:\prueba`:

- [ ] **Preparar la migración.** Este comando crea la base con la estructura anterior y después **termina con un error, que es lo esperado**:

  ```powershell
  java -jar backend-0.0.1-SNAPSHOT.jar "--spring.flyway.target=1"
  ```

- [ ] **Arranque y migración.** Ejecutar `java -jar backend-0.0.1-SNAPSHOT.jar` y abrir <http://127.0.0.1:8081>. En `%LOCALAPPDATA%\SistemaFacturacion` tiene que aparecer un archivo `facturacion-antes-de-actualizar-….db`.
- [ ] **Guardado.** Cargar una empresa con tildes y eñes, un servicio, un comprobante y un cobro. Cerrar la ventana de PowerShell, volver a ejecutar el sistema y comprobar que sigue todo.
- [ ] **Recarga.** En la pantalla Empresas, apretar F5: tiene que volver a la misma pantalla.
- [ ] **Copia.** En `%OneDrive%\SistemaFacturacion\copias` tiene que estar la copia de hoy, y también en onedrive.com. En Inicio no tiene que aparecer el aviso de copias.
- [ ] **PDF.** Adjuntar un PDF a un comprobante y abrirlo. A los 10 minutos tiene que estar en `%OneDrive%\SistemaFacturacion\copias\pdf`.
- [ ] **Clave de correo.** En «Cuenta de correo», cargar la cuenta de Gmail y su contraseña de aplicación. Se necesita la verificación en dos pasos. Tiene que decir que Google la aceptó. Abrir `%LOCALAPPDATA%\SistemaFacturacion\correo.properties` con el Bloc de notas: la clave no se tiene que poder leer.
- [ ] **Envío.** Cerrar y volver a abrir el sistema, y enviar el PDF a un correo propio. Comprobar que llegue con el archivo adjunto.
- [ ] **Firma.** El correo recibido y el PDF de «Reportes» tienen que mostrar el nombre y la firma reales.
- [ ] **Carga de varios PDF.** Con facturas de ARCA y recibos reales, comprobar que cada uno se asocie a su comprobante.
- [ ] **Reportes.** Descargar los dos Excel y abrirlos con Microsoft Excel.
- [ ] **Recuperación.** Seguir «Probar una copia sin tocar los datos en uso» de la [guía de recuperación](guia-de-recuperacion.md). La copia de hoy se hizo al arrancar: para que incluya los datos cargados, borrarla y volver a abrir el sistema antes de probar.

Si algo falla, el detalle está en `%LOCALAPPDATA%\SistemaFacturacion\registro\facturacion.log`.

Al terminar, borrar la carpeta `%LOCALAPPDATA%\SistemaFacturacion` y las copias de prueba, para empezar sin datos de prueba. **No hacerlo si ya se cargaron datos reales.**
