# 008 · Versiones y configuración de SQLite

**Estado:** aceptada · **Fecha:** 2026-12-26

## Contexto

Spring Boot, Hibernate y Flyway deben funcionar en conjunto con SQLite. Se probó la combinación en un proyecto descartable, en Linux.

## Decisión

| Pieza | Versión |
|---|---|
| Java | 25 LTS |
| Spring Boot | 4.2.1 |
| Hibernate, con `hibernate-community-dialects` | 7.4.18.Final |
| Flyway | 12.11.0 |
| `sqlite-jdbc` | 3.53.4.0 |

En el proyecto se fijan solo Java y Spring Boot. Las demás versiones las administra Spring Boot.

- **Fechas:** se guardan como texto ISO (`2026-03-31`) mediante conversores en el adaptador de persistencia. Sin ellos, Hibernate falló al leer fechas guardadas en columnas `TEXT`.
- **Claves foráneas:** se activan en la conexión con `foreign_keys=true`.
- **Validación:** se usa `spring.jpa.hibernate.ddl-auto=validate`. Los identificadores se declaran con `columnDefinition = "integer"`, porque la validación rechaza el `INTEGER` de SQLite para un `Long`.
- **Migraciones:** los archivos SQL no abren ni cierran transacciones. De eso se ocupa Flyway.

## Alternativas

- **Flyway más reciente que el administrado por Spring Boot:** obliga a mantener la compatibilidad por cuenta propia.
- **Desactivar la validación de Hibernate:** también funcionó, pero no detecta al arrancar las diferencias entre las entidades y las tablas.

## Consecuencias

- Las fechas en texto ISO se pueden filtrar y ordenar en SQL, a diferencia de los importes ([005](005-importes-en-sqlite.md)).
- El soporte de SQLite en Hibernate es comunitario. Si presenta problemas, el cambio queda limitado a los adaptadores de persistencia.
- Falta comprobar la combinación en Windows y con el volumen de RNF-05.
