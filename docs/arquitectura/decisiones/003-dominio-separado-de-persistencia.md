# 003 · Dominio separado de la persistencia

**Estado:** aceptada · **Fecha:** 2026-12-26

## Contexto

Se quiere poder cambiar la persistencia sin modificar las reglas de negocio.

## Decisión

Las clases de dominio son Java puro. Hay un adaptador de persistencia separado, con sus propias entidades JPA y la conversión entre ambas representaciones.

- Hay un puerto de repositorio por agregado, no un servicio de persistencia general.
- Los puertos reciben y devuelven objetos de dominio. Las entidades JPA no salen del adaptador.
- La transacción la abre el caso de uso, no el repositorio.

## Alternativas

- **Anotaciones JPA en el dominio:** requiere menos código, pero ata las reglas a JPA.
- **Un servicio de persistencia único:** concentra el guardado de todos los agregados en una misma pieza.

## Consecuencias

- El dominio se prueba sin base de datos ni Spring.
- Cada agregado requiere entidades y conversiones adicionales. Un campo nuevo debe agregarse en ambos lados, y las pruebas del adaptador deben comprobar que se guarda y se recupera.
