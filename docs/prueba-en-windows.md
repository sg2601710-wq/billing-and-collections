# Sistema de Facturación · Prueba en Windows

Comprueba en la PC de uso lo que solo se probó en Linux (decisión [008](arquitectura/decisiones/008-versiones-y-configuracion-de-sqlite.md)).

## 1. Armar el instalador

Lo arma GitHub en una máquina con Windows, que antes corre todas las pruebas, lo instala y comprueba que abra (decisión [010](arquitectura/decisiones/010-instalador-de-windows.md)). En la carpeta del repositorio público, ya actualizado:

```bash
git tag v1.0.0
git push origin v1.0.0
```

A los 10 o 15 minutos queda `SistemaDeFacturacion-1.0.0.exe` en la sección Releases. Si falla, no se publica nada y el motivo está en la pestaña Actions. Cada versión lleva un número mayor que la anterior, y una etiqueta ya publicada no se vuelve a usar.

Para probar sin publicar: pestaña Actions, «Instalador de Windows», «Run workflow». El archivo queda al pie de esa ejecución.

## 2. Preparar la PC

- [ ] Anotar la versión: tecla Windows + R, escribir `winver` y aceptar. Se necesita Windows 10 u 11 de 64 bits.
- [ ] Comprobar que OneDrive tenga la sesión iniciada y esté sincronizando.
- [ ] Poner el nombre y la firma reales, que no están en el repositorio. En `%LOCALAPPDATA%\SistemaFacturacion` (crear la carpeta si no existe) guardar la imagen como `firma.jpg` y, con el Bloc de notas, este texto como `configuracion.yaml`. Sin esto, los correos y los reportes salen con los datos de ejemplo:

  ```yaml
  facturacion:
    nombre-remitente: NOMBRE Y APELLIDO
    firma: file:${facturacion.carpeta-datos}/firma.jpg
  ```

- [ ] Descargar el instalador desde Releases y abrirlo. Windows avisa que el editor es desconocido, porque no tiene firma digital: «Más información» y «Ejecutar de todas formas». Tiene que quedar el ícono en el escritorio.

## 3. Probar

- [ ] **Preparar la migración.** Antes de abrir el sistema por primera vez, ejecutar esto en PowerShell. Crea la base con la estructura anterior y después **muestra que no se pudo abrir, que es lo esperado**:

  ```powershell
  & "$env:LOCALAPPDATA\Sistema de Facturacion\Sistema de Facturacion.exe" "--spring.flyway.target=1"
  ```

- [ ] **Arranque y migración.** Abrir el ícono del escritorio. El navegador se tiene que abrir solo, en menos de 15 segundos. En `%LOCALAPPDATA%\SistemaFacturacion` tiene que aparecer un archivo `facturacion-antes-de-actualizar-….db`.
- [ ] **Guardado.** Cargar una empresa con tildes y eñes, un servicio, un comprobante y un cobro. Apretar «Salir», volver a abrir el ícono y comprobar que sigue todo.
- [ ] **Doble apertura.** Con el sistema abierto, volver a abrir el ícono: solo tiene que mostrar otra vez la pantalla.
- [ ] **Recarga.** En la pantalla Empresas, apretar F5: tiene que volver a la misma pantalla.
- [ ] **Copia.** En `%OneDrive%\SistemaFacturacion\copias` tiene que estar la copia de hoy, y también en onedrive.com. En Inicio no tiene que aparecer el aviso de copias.
- [ ] **PDF.** Adjuntar un PDF a un comprobante y abrirlo. A los 10 minutos tiene que estar en `%OneDrive%\SistemaFacturacion\copias\pdf`.
- [ ] **Clave de correo.** En «Cuenta de correo», cargar la cuenta de Gmail y su contraseña de aplicación. Se necesita la verificación en dos pasos. Tiene que decir que Google la aceptó. Abrir `%LOCALAPPDATA%\SistemaFacturacion\correo.properties` con el Bloc de notas: la clave no se tiene que poder leer.
- [ ] **Envío.** Cerrar y volver a abrir el sistema, y enviar el PDF a un correo propio. Comprobar que llegue con el archivo adjunto.
- [ ] **Firma.** El correo recibido y el PDF de «Reportes» tienen que mostrar el nombre y la firma reales.
- [ ] **Carga de varios PDF.** Con facturas de ARCA y recibos reales, comprobar que cada uno se asocie a su comprobante.
- [ ] **Reportes.** Descargar los dos Excel y abrirlos con Microsoft Excel.
- [ ] **Recuperación.** Seguir «Probar una copia sin tocar los datos en uso» de la [guía de recuperación](guia-de-recuperacion.md). La copia de hoy se hizo al arrancar: para que incluya los datos cargados, borrarla y volver a abrir el sistema antes de probar.

## 4. Probar una actualización

- [ ] Apretar «Salir», instalar una versión con número mayor y abrirla: tienen que seguir los datos.
- [ ] Volver a la anterior: «Salir», desinstalar desde Configuración, Aplicaciones, e instalar la versión vieja. Desinstalar no borra los datos. Si la versión nueva había cambiado la base, hay que seguir la [guía de recuperación](guia-de-recuperacion.md).

## 5. Probar con la persona usuaria

- [ ] Después de una explicación de 30 minutos, tiene que lograr sin ayuda: generar los comprobantes del mes, completar una factura, registrar un cobro y consultar cuánto debe una empresa (RNF-03).

Si algo falla, el detalle está en `%LOCALAPPDATA%\SistemaFacturacion\registro\facturacion.log`.

Al terminar, borrar la carpeta `%LOCALAPPDATA%\SistemaFacturacion` y las copias de prueba, para empezar sin datos de prueba. Conservar `firma.jpg` y `configuracion.yaml`. **No hacerlo si ya se cargaron datos reales.**
