# 006 · Control automático de los límites

**Estado:** rechazada · **Fecha:** 2026-12-26

## Contexto

En un único proyecto Maven, Java no impide por sí solo que un módulo use clases públicas internas de otro.

## Propuesta rechazada

Agregar Spring Modulith con una prueba que falle si se rompen los límites o aparecen dependencias circulares entre módulos.

## Motivo

No se considera necesario agregar esta herramienta. Los límites se controlan con revisión manual.

## Alternativas

- **Un proyecto Maven por módulo:** el control ocurre al compilar, con más configuración.
- **ArchUnit directamente:** permite el mismo control, pero hay que escribir las reglas.
- **Solo revisión manual:** no agrega dependencias, pero es fácil pasar por alto una violación.

## Consecuencias

- No se agrega la dependencia.
- Una violación de los límites compila sin avisar, por lo que debe detectarse al revisar los cambios.
