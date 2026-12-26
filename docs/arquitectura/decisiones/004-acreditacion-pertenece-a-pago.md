# 004 · `Acreditacion` pertenece a `Pago`

**Estado:** aceptada · **Fecha:** 2026-12-26

## Contexto

El diagrama de clases asocia `Acreditacion` tanto con `Pago` como con `Comprobante`. Si ambos la guardaran, podrían contradecirse.

## Decisión

`Pago` contiene sus acreditaciones y es el único que las crea, modifica o elimina. Cada una referencia al comprobante por su identificador.

- `Pago` garantiza que lo aplicado más lo descartado no supere lo recibido.
- El saldo del comprobante se calcula con su total, las acreditaciones, las retenciones y la diferencia aceptada. No se guarda por separado.

## Alternativas

- **Pertenece a `Comprobante`:** dificulta controlar cuánto queda disponible de un pago distribuido entre varios comprobantes.
- **Agregado independiente:** ninguna de las dos clases garantizaría por sí sola los límites del importe.

## Consecuencias

- Las operaciones que afectan pagos y comprobantes se coordinan en un caso de uso, dentro de una transacción.
- El adaptador debe permitir buscar acreditaciones por comprobante.
- El diagrama de clases no cambia: la relación conceptual sigue siendo la misma.
