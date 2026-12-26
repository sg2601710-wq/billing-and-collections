# 005 · Representación de importes en SQLite

**Estado:** aceptada · **Fecha:** 2026-12-26

## Contexto

RNF-08 exige decimales exactos. SQLite no tiene un tipo decimal exacto y una columna `DECIMAL` puede guardar valores en punto flotante.

## Decisión

El dominio usa `BigDecimal`. Todos los importes, honorarios y porcentajes se guardan como texto decimal, sin notación científica.

- Las columnas se declaran `TEXT`. Con `DECIMAL` o `NUMERIC`, SQLite convertiría el texto a número y podría perder exactitud.
- Las sumas, comparaciones y ordenamientos por importe se hacen en Java, no en SQL. `SUM` usa punto flotante y el texto se ordena alfabéticamente: `"1000.00"` queda antes que `"200.00"`.

## Alternativas

- **Centavos como enteros y honorarios como texto:** permite sumar y ordenar totales en SQL, pero usa dos representaciones y es menos legible al abrir la base.
- **Columnas `DECIMAL` o `REAL`:** no garantizan exactitud.

## Consecuencias

- Hay una sola representación, legible al abrir la base, y una sola conversión dentro del adaptador de persistencia.
- Las consultas de deuda deben cargar los importes en Java. Su rendimiento se comprueba con el volumen de RNF-05 y los tiempos de RNF-06.
