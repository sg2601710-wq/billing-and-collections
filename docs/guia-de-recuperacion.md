# Sistema de Facturación · Guía de recuperación

Para el responsable técnico. Explica cómo volver a tener los datos si se rompe la computadora, se daña la base o falla una actualización (RNF-13 y RNF-15).

## Dónde está cada cosa

| Qué | Dónde |
|---|---|
| Base en uso | `%LOCALAPPDATA%\SistemaFacturacion\facturacion.db` |
| PDF adjuntos | `%LOCALAPPDATA%\SistemaFacturacion\pdf` |
| Cuenta de correo, con la clave cifrada | `%LOCALAPPDATA%\SistemaFacturacion\correo.properties` |
| Copias diarias | `%OneDrive%\SistemaFacturacion\copias\facturacion-AAAA-MM-DD.db` |
| Copia de los PDF | `%OneDrive%\SistemaFacturacion\copias\pdf` |
| Copia previa a una actualización | `%LOCALAPPDATA%\SistemaFacturacion\facturacion-antes-de-actualizar-….db` |
| Errores técnicos | `%LOCALAPPDATA%\SistemaFacturacion\registro\facturacion.log` |

Las rutas se pueden pegar tal cual en la barra del Explorador de archivos.

La copia se hace la primera vez que el sistema está encendido cada día. **Contiene lo cargado hasta ese momento**: lo que se registró después, ese mismo día, hay que volver a cargarlo. Se conservan las 30 más recientes y la última de cada uno de los últimos 12 meses.

Los PDF nuevos se copian cada 10 minutos mientras el sistema está abierto, y no se borran nunca de la copia. La cuenta de correo no se copia, a propósito, para que la clave no salga de la PC.

## Recuperar los datos

1. Cerrá el sistema.
2. Cambiá el nombre de la carpeta `%LOCALAPPDATA%\SistemaFacturacion`, por ejemplo a `SistemaFacturacion-anterior`. No la borres: puede servir para rescatar lo último que se cargó. No copies solo `facturacion.db` encima de la anterior, porque un archivo `facturacion.db-journal` viejo dañaría la base recuperada.
3. Creá de nuevo la carpeta `%LOCALAPPDATA%\SistemaFacturacion`, vacía.
4. Copiá ahí la copia más reciente y cambiale el nombre a `facturacion.db`. Si la computadora es nueva, primero iniciá sesión en OneDrive, o bajá el archivo desde onedrive.com.
5. Copiá también la carpeta `pdf` completa que está junto a las copias.
6. Abrí el sistema.
7. Revisá que estén los últimos comprobantes y cobros, y volvé a cargar los que falten. Abrí algún PDF para comprobar que se copiaron.
8. Si la computadora es nueva o se reinstaló Windows, creá otra contraseña de aplicación de Google y cargala en «Cuenta de correo». La anterior no se puede descifrar: conviene borrarla desde la cuenta de Google. Si es la misma PC y el mismo usuario, alcanza con copiar `correo.properties` desde la carpeta anterior.

Si se recupera porque falló una actualización, hay que desinstalar el sistema, instalar la versión anterior, que está en Releases del repositorio público, y usar la copia `facturacion-antes-de-actualizar-….db` en el paso 4.

## Probar una copia sin tocar los datos en uso

Conviene hacerlo antes de cargar datos reales y cada tanto. Con el sistema cerrado, en PowerShell:

```powershell
mkdir C:\prueba-copia
copy "$env:OneDrive\SistemaFacturacion\copias\facturacion-2026-12-28.db" C:\prueba-copia\facturacion.db
$env:FACTURACION_CARPETA_DATOS = "C:\prueba-copia"
$env:FACTURACION_CARPETA_COPIAS = "C:\no-copiar"
& "$env:LOCALAPPDATA\Sistema de Facturacion\Sistema de Facturacion.exe"
```

Cambiá la fecha por la de la copia. Se abre el navegador y tienen que verse los datos. El aviso de que no hay copias de seguridad es esperable, porque la segunda variable las desactiva para no mezclarlas con las reales. Al terminar, apretá «Salir», cerrá PowerShell y borrá `C:\prueba-copia`.

## Si aparece el aviso de copias en la pantalla inicial

- **No se encontró la carpeta de OneDrive:** OneDrive no está instalado o no tiene la sesión iniciada. Después de resolverlo, cerrá y volvé a abrir el sistema. Si la carpeta está en otro lugar, indicala en la variable de entorno `FACTURACION_CARPETA_COPIAS`.
- **No se pudo hacer la copia de hoy:** el motivo está en `facturacion.log`. Suele ser falta de espacio en el disco.

El sistema deja la copia en la carpeta, pero **no sabe si OneDrive llegó a subirla**. Cada tanto, revisá en onedrive.com que esté la de hoy.
