# 001 · Monolito simple

**Estado:** aceptada · **Fecha:** 2026-12-26

## Contexto

El sistema lo usa una sola persona en una única PC (RNF-01). Las clases del negocio están muy relacionadas entre sí y se quiere programarlas como en el diagrama de clases.

## Decisión

Un único proceso y un único proyecto Maven, sin división en módulos de negocio. Todas las clases de negocio comparten el paquete `dominio` y pueden referenciarse directamente.

## Alternativas

- **Monolito modular:** limita las dependencias entre partes del negocio, pero obliga a invertir relaciones del diagrama o a reemplazarlas por identificadores.
- **Microservicios:** agregan despliegue y comunicación en red sin beneficio para una aplicación local.

## Consecuencias

- Las relaciones del diagrama se pueden programar sin restricciones entre módulos.
- Una operación puede usar una sola transacción.
- No hay límites internos que contengan el acoplamiento entre las distintas partes del negocio.
