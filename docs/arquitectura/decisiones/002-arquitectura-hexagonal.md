# 002 · Arquitectura hexagonal con adaptadores `in` y `out`

**Estado:** aceptada · **Fecha:** 2026-12-26

## Contexto

Las reglas de dinero, saldos y fechas deben poder probarse de forma aislada (RNF-14). Además, pueden cambiar implementaciones como el correo o el almacenamiento.

## Decisión

El backend se divide en `dominio`, `puertos`, `aplicacion` y `adaptadores`. Los puertos y los adaptadores se separan en `in` (entrada a la aplicación) y `out` (salida hacia lo externo).

- **Salida:** cada dependencia externa tiene una interfaz en `puertos/out`. Incluye repositorios, correo, archivos PDF, copias de seguridad y cifrado de la clave.
- **Entrada:** cada caso de uso tiene una interfaz en `puertos/in`, implementada por una clase de `aplicacion`. Los controladores dependen de la interfaz.

## Alternativas

- **Sin interfaces de entrada:** el controlador llamaría directamente a la clase del caso de uso. Requiere menos archivos, pero deja implícito lo que ofrece la aplicación.
- **Puertos dentro de `aplicacion`:** es equivalente. Se prefirió un directorio propio para que los puertos se vean a primer nivel.
- **Capas tradicionales:** menos archivos, pero las reglas suelen quedar atadas a la base de datos.

## Consecuencias

- Se puede reemplazar un adaptador de salida sin modificar el dominio ni los casos de uso.
- Cada caso de uso requiere una interfaz y una clase, aunque tenga una sola implementación.
- Hay más clases y directorios que en una arquitectura por capas.
