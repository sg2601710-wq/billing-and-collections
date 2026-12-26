# Sistema de Facturación · Arquitectura

**Estado:** las decisiones 001 a 005, 007 y 008 están aceptadas. La 006 fue rechazada. Las referencias RN remiten a las [reglas de negocio](../especificacion/reglas-de-negocio.md), las RF a los [requerimientos funcionales](../especificacion/requerimientos-funcionales.md) y las RNF a los [requerimientos no funcionales](../especificacion/requerimientos-no-funcionales.md).

## Resumen

El backend es un monolito modular en Spring Boot, con arquitectura hexagonal dentro de cada módulo. Se ejecuta como un único proceso local, sirve la aplicación Angular compilada y guarda los datos en SQLite. Angular se comunica por la API REST y no contiene reglas de negocio.

## Módulos

| Módulo | Responsabilidad |
|---|---|
| `empresas` | Empresas, contactos, servicios, vigencias, honorarios, órdenes de compra y descripciones habituales |
| `facturacion` | Comprobantes y sus PDF, pagos, acreditaciones, anticipos, retenciones, bancos y deuda |
| `envios` | Envío de comprobantes por correo e historial de envíos |

```mermaid
flowchart LR
    envios --> facturacion --> empresas
    envios --> empresas
```

- Las flechas indican las únicas dependencias permitidas.
- Un módulo usa a otro solo mediante sus `puertos/in` y sus eventos. No accede a su dominio interno, a sus repositorios ni a sus tablas.
- En sentido inverso se usan eventos internos síncronos, dentro de la misma transacción. Por ejemplo, `empresas` informa que se cargó un CUIT y `facturacion` completa los comprobantes que lo esperaban (RF-006).

## Estructura de un módulo

```text
facturacion/
├── dominio/                  Pago, Acreditacion, Comprobante
├── puertos/
│   ├── in/                   RegistrarTransferencia (interfaz)
│   └── out/                  PagoRepository (interfaz)
├── aplicacion/               RegistrarTransferenciaService
└── adaptadores/
    ├── in/
    │   └── web/              PagoController
    └── out/
        └── persistencia/     PagoEntity, PagoMapper, PagoRepositoryJpa
```

| Parte | Contiene | Puede depender de |
|---|---|---|
| `dominio` | Reglas y cálculos en Java puro | Nada externo al dominio |
| `puertos/in` | Interfaces de lo que el módulo ofrece | `dominio` |
| `puertos/out` | Interfaces de lo que el módulo necesita | `dominio` |
| `aplicacion` | Casos de uso: implementan `puertos/in` y usan `puertos/out` | `dominio` y `puertos` |
| `adaptadores/in` | Lo que llama al sistema: controladores REST | `puertos/in` y `dominio` |
| `adaptadores/out` | Lo que el sistema llama: base de datos, archivos y correo. Implementan `puertos/out` | `puertos/out` y `dominio` |

Las transacciones se abren en los casos de uso con `@Transactional`, única dependencia de Spring prevista en `aplicacion` junto con el registro de componentes y la publicación de eventos.

## Recorrido de una operación

Registrar una transferencia distribuida entre dos facturas:

1. `PagoController` recibe la solicitud y llama al puerto `RegistrarTransferencia`.
2. `RegistrarTransferenciaService` implementa ese puerto, abre la transacción y obtiene los comprobantes.
3. `Pago` valida la distribución y crea las acreditaciones.
4. El caso de uso guarda mediante `PagoRepository`.
5. `PagoRepositoryJpa` convierte `Pago` en `PagoEntity` y lo guarda en SQLite.
6. Se confirma la transacción completa o se deshace por completo (RNF-07).

## Otras definiciones

- **Correo:** se envía fuera de la transacción y después se guarda el resultado en una operación corta. SQLite admite un solo escritor a la vez y un envío lento bloquearía otros guardados. Si el sistema se cierra entre el envío y el guardado, el correo puede haber salido sin quedar registrado.
- **Correcciones:** se guarda el estado actual y los valores anteriores se anotan en el registro de cambios (RNF-09). No se usa event sourcing.
- **Copias de seguridad:** su código se ubica en un paquete técnico, `respaldo`, que no es un módulo de negocio.

## Decisiones

| N.º | Decisión | Estado |
|---|---|---|
| [001](decisiones/001-monolito-modular.md) | Monolito modular con tres módulos | Aceptada |
| [002](decisiones/002-arquitectura-hexagonal.md) | Arquitectura hexagonal con adaptadores `in` y `out` | Aceptada |
| [003](decisiones/003-dominio-separado-de-persistencia.md) | Dominio separado de la persistencia | Aceptada |
| [004](decisiones/004-acreditacion-pertenece-a-pago.md) | `Acreditacion` pertenece a `Pago` | Aceptada |
| [005](decisiones/005-importes-en-sqlite.md) | Representación de importes en SQLite | Aceptada |
| [006](decisiones/006-control-de-limites.md) | Control automático de los límites | Rechazada |
| [007](decisiones/007-migraciones-de-la-base.md) | Migraciones versionadas de la base | Aceptada |
| [008](decisiones/008-versiones-y-configuracion-de-sqlite.md) | Versiones y configuración de SQLite | Aceptada |

## Pendientes

- Probar en Windows la combinación de la decisión 008.
- Medir las consultas de deuda con el volumen de RNF-05 y los tiempos de RNF-06.
