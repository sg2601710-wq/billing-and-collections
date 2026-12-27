# 002 · Arquitectura hexagonal con adaptadores `in` y `out`

**Estado:** aceptada · **Fecha:** 2026-12-26

## Contexto

Las reglas de dinero, saldos y fechas deben poder probarse de forma aislada (RNF-14). Además, pueden cambiar implementaciones como el correo o el almacenamiento.

## Decisión

El backend se divide en `dominio`, `puertos`, `aplicacion` y `adaptadores`. Los puertos y los adaptadores se separan en `in` (entrada a la aplicación) y `out` (salida hacia lo externo).

- **Salida:** cada dependencia externa tiene una interfaz en `puertos/out`. Incluye repositorios, correo, archivos PDF, copias de seguridad y cifrado de la clave.
- **Entrada:** las interfaces de `puertos/in` las implementan clases de `aplicacion`, y los controladores dependen de ellas. Hay una interfaz por entidad para el ABMC, como `GestionarEmpresas`, y una propia para cada operación con reglas de peso, como `RegistrarTransferencia`.

## Alternativas

- **Sin interfaces de entrada:** el controlador llamaría directamente a la clase del caso de uso. Requiere menos archivos, pero deja implícito lo que ofrece la aplicación.
- **Una interfaz por cada operación del ABMC:** deja cada operación explícita, pero suma cuatro interfaces por entidad que implementa una misma clase y usa un mismo controlador.
- **Puertos dentro de `aplicacion`:** es equivalente. Se prefirió un directorio propio para que los puertos se vean a primer nivel.
- **Capas tradicionales:** menos archivos, pero las reglas suelen quedar atadas a la base de datos.

## Consecuencias

- Se puede reemplazar un adaptador de salida sin modificar el dominio ni los casos de uso.
- Cada ABMC y cada operación con reglas de peso requieren una interfaz y una clase, aunque tengan una sola implementación.
- Hay más clases y directorios que en una arquitectura por capas.
