# 007 · Migraciones versionadas de la base

**Estado:** aceptada · **Fecha:** 2026-12-26

## Contexto

RNF-13 exige conservar los datos al actualizar, hacer una copia antes de cambiar la estructura y no arrancar con datos a medias si el cambio falla.

## Decisión

Usar Flyway con archivos SQL versionados. Antes de aplicar migraciones pendientes se genera una copia de la base. Si una falla, el sistema no arranca.

## Alternativas

- **Actualización automática del esquema con Hibernate:** no deja un historial controlado y no resuelve la transformación de datos.
- **Scripts manuales:** no agregan dependencias, pero son fáciles de omitir o repetir.

## Consecuencias

- Agrega una dependencia.
- Una migración ya instalada no se modifica: se corrige con otra nueva.
- La copia debe hacerse con un mecanismo de SQLite que garantice su consistencia, no copiando el archivo mientras está en uso.
