# 001 · Monolito modular con tres módulos

**Estado:** aceptada · **Fecha:** 2026-12-26

## Contexto

El sistema lo usa una sola persona en una única PC (RNF-01). Se busca bajo acoplamiento y alta cohesión sin complicar la instalación.

## Decisión

Un único proceso y un único proyecto Maven, dividido en `empresas`, `facturacion` y `envios`. Las dependencias van de `envios` a `facturacion` y a `empresas`, y de `facturacion` a `empresas`. En sentido inverso se usan eventos internos síncronos.

Comprobantes y cobros comparten módulo porque sus reglas se cruzan: eliminar un comprobante libera pagos (RF-009), reasignarlo arrastra cobros exclusivos (RF-021) y un pago impide borrar la descripción (RF-007).

## Alternativas

- **Comprobantes y cobros en módulos separados:** crea una dependencia circular.
- **Monolito sin módulos:** más simple al comienzo, pero sin límites que contengan el acoplamiento.
- **Microservicios:** agregan despliegue y comunicación en red sin beneficio para una aplicación local.

## Consecuencias

- Una operación que abarca varios módulos puede usar una sola transacción.
- `facturacion` será el módulo más grande. Se reconsiderará dividirlo solo si aparece un límite sin dependencias circulares.
