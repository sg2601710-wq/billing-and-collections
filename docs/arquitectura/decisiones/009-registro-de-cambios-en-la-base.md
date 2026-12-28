# 009 · Registro de cambios con disparadores de SQLite

**Estado:** aceptada · **Fecha:** 2026-12-28

## Contexto

RNF-09 pide registrar las eliminaciones y las correcciones de importes, fechas y destinos de cobros y comprobantes, con la fecha y hora y los valores anteriores. Es un registro interno, sin pantalla.

## Decisión

La tabla `registro_de_cambio` se completa con disparadores (*triggers*) de SQLite sobre `comprobante`, `factura`, `retencion`, `pago`, `transferencia`, `cheque`, `acreditacion` y `servicio`. Cada uno guarda la fila anterior como JSON. En las correcciones solo registra si cambió alguno de los datos.

## Alternativas

- **Registrarlo desde los casos de uso, en Java:** permite guardar el motivo con palabras del negocio, pero agrega clases y cada operación nueva tiene que acordarse de llamarlo.
- **Hibernate Envers:** agrega una dependencia y una tabla de historial por entidad.

## Consecuencias

- Ninguna operación puede quedar sin registrar, y se guarda en la misma transacción que el cambio.
- Al corregir las retenciones o lo aplicado de un pago, Hibernate reescribe todas sus filas. Por eso quedan registradas todas como eliminadas, aunque haya cambiado una.
- Una migración que agregue o renombre columnas en esas tablas tiene que volver a crear sus disparadores.
- Para consultarlo hace falta un programa que abra SQLite.
