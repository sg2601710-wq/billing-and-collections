# Sistema de Facturación · Requerimientos no funcionales

**Estado:** definidos en entrevista y confirmados por el responsable del proyecto, salvo lo indicado en [Pendientes](#pendientes). Las referencias RN remiten a las [reglas de negocio](reglas-de-negocio.md) y las RF a los [requerimientos funcionales](requerimientos-funcionales.md).

## Roles

| Rol | Participación |
|---|---|
| Persona usuaria | Única operadora. No tiene perfil técnico, por lo que no se le piden tareas técnicas. |
| Responsable técnico | Instala, configura, actualiza y resuelve problemas. |

## Uso y entorno

### RNF-01 · Entorno de ejecución

El sistema lo usa una sola persona, de forma local, en una única PC con Windows.

- Es una aplicación web de escritorio. Los dispositivos móviles quedan fuera del alcance.
- Funciona en las versiones actuales de Chrome y Edge, en pantallas desde 1366 × 768.

### RNF-02 · Funcionamiento sin internet

Todas las operaciones funcionan sin conexión, salvo el envío de correos y la subida de las copias a Google Drive.

### RNF-03 · Sencillez de uso

La sencillez es prioritaria.

- Después de una explicación de 30 minutos, la persona usuaria logra sin ayuda generar los comprobantes del mes, completar una factura, registrar un cobro y consultar cuánto debe una empresa.
- Esas cuatro acciones se inician desde la pantalla principal.
- Los textos usan el vocabulario de su planilla (empresa, factura, cheque), sin términos técnicos ni en inglés.
- Cada mensaje de error dice qué pasó y qué hacer. No se pierde lo que ya estaba escrito.
- Antes de eliminar se muestra qué se va a borrar y qué saldos cambian.
- La letra mide 16 px como mínimo, el contraste es adecuado y los estados se indican con texto además de color.

### RNF-04 · Abrir y apagar el sistema

- Un ícono del escritorio inicia el sistema y abre el navegador cuando está listo. Si ya estaba iniciado, solo vuelve a mostrar la pantalla, sin iniciar un segundo proceso.
- El botón «Salir», dentro de la aplicación, espera a que termine lo que se esté guardando, apaga el sistema e informa que ya se puede cerrar la ventana.
- Cerrar la pestaña sin usar «Salir» deja el sistema encendido y no afecta los datos.

## Capacidad y rendimiento

### RNF-05 · Volumen de referencia

El sistema se prueba con 200 empresas, 2.000 comprobantes por año y 10 años de datos disponibles, sin archivar ni borrar. Es una referencia para las pruebas, no un límite de uso.

### RNF-06 · Tiempos de respuesta

Con el volumen de RNF-05 y en la PC de uso, que tiene disco SSD:

| Acción | Máximo |
|---|---|
| Abrir una pantalla, buscar o guardar | 1 segundo |
| Generar todos los comprobantes del mes | 5 segundos |
| Desde abrir el ícono hasta ver la pantalla inicial | 15 segundos |

Si una acción supera 1 segundo, se muestra un indicador de proceso y se bloquea su botón para evitar repetirla. El envío de correos queda fuera de estos máximos.

## Integridad y exactitud

### RNF-07 · Transacciones completas

Si una transacción se interrumpe, por ejemplo por un corte de luz, se deshace por completo. Una transferencia distribuida entre dos facturas registra ambas acreditaciones o ninguna.

En la generación mensual, cada comprobante es una transacción. Se conservan los ya creados y los que faltan siguen pendientes de generar.

### RNF-08 · Exactitud de los importes

- Los cálculos usan decimales exactos.
- El honorario se guarda sin redondear y es la base del siguiente aumento.
- Solo el total final del comprobante se redondea a centavos, con la mitad hacia arriba. Un honorario de $107.501,075 da un recibo de $107.501,08.
- En facturas prevalece el total de ARCA si difiere.

**Reglas:** RN-048, RN-049 y RN-179. El redondeo del total final precisa lo indicado en RN-049.

### RNF-09 · Registro de cambios

Se registran las eliminaciones y las correcciones de importes, fechas y destinos de cobros y comprobantes, con la fecha y hora del cambio y los valores anteriores. Es un registro interno para el responsable técnico, sin pantalla propia.

## Seguridad

### RNF-10 · Acceso

El sistema abre sin usuario ni contraseña propios y confía en la sesión de Windows. Solo acepta conexiones desde la misma PC.

### RNF-11 · Credencial de correo

Los envíos usan una única cuenta de Google con contraseña de aplicación, configurada por el responsable técnico. La clave se guarda cifrada con la protección de Windows y no aparece en pantallas, archivos de registro ni copias de seguridad.

## Operación y mantenimiento

### RNF-12 · Diagnóstico de errores

La persona usuaria ve un mensaje claro en español. El detalle técnico queda en un archivo para el responsable técnico.

### RNF-13 · Instalación y actualización

- La instalación no requiere instalar Java por separado.
- Las actualizaciones se instalan manualmente, sin búsqueda automática por internet.
- La base de datos y los PDF se guardan en una carpeta separada de la aplicación. Actualizar o reinstalar no los modifica.
- Si una versión cambia la estructura de la base, antes se hace una copia automática.
- Si ese cambio falla, el sistema no arranca con datos a medias, muestra un mensaje y permite volver a la versión anterior con la copia.

### RNF-14 · Pruebas automáticas

Las reglas que calculan dinero, saldos y fechas tienen pruebas automáticas. Una versión no se instala si alguna falla. Los ejemplos numéricos de las RN y los RF sirven como casos de prueba. No se exige un porcentaje de cobertura general.

### RNF-15 · Copias de seguridad

- Ante la rotura del disco se pierde como máximo un día de trabajo.
- Las copias se guardan en una carpeta sincronizada con Google Drive.

El resto de la definición está en [Pendientes](#pendientes).

## Pendientes

| Requerimiento | Decisión pendiente | Propuesta sin confirmar |
|---|---|---|
| RNF-15 | Momento y contenido de la copia | La primera vez que se usa el sistema cada día. Incluye la base completa y los PDF nuevos. |
| RNF-15 | Cantidad de copias | Las últimas 30 diarias y una por mes durante 12 meses, con borrado automático de las más viejas. |
| RNF-15 | Recuperación | A cargo del responsable técnico, con una guía escrita, en menos de una hora y probada antes de la entrega. |
| RNF-01 | Versión de Windows | Windows 10 u 11 de 64 bits, a verificar en la PC de uso. |

Conviene resolver las copias de seguridad antes de cargar datos reales.
