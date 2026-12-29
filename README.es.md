# Sistema de Facturación

[English](README.md)

Aplicación de escritorio para que un profesional independiente lleve la facturación de sus clientes: qué hay que facturar cada mes, quién debe, cuánto y desde cuándo. Funciona en una sola PC con Windows, sin servidor, y solo necesita internet para enviar correos.

Reemplaza las planillas de Excel que usaba un cliente real. Todos los nombres, importes y capturas de este repositorio son inventados.

![Deuda de una empresa](docs/capturas/deuda.png)

## Qué hace

- **Comprobantes:** genera las facturas y los recibos de cada mes según los servicios y honorarios de cada empresa. No los emite en ARCA: registra los que ya se emitieron.
- **Cobros:** transferencias, cheques y efectivo, repartidos entre varios comprobantes, con retenciones y anticipos.
- **Deuda:** saldo y vencimientos de cada empresa, hoy o al cierre de cualquier día anterior.
- **Correo:** reconoce a qué comprobante corresponde cada PDF y los envía por Gmail.
- **Reportes:** deuda por empresa en Excel y en PDF, y listado de comprobantes en Excel.
- **Copias de seguridad:** una por día en la carpeta de OneDrive.

![Reportes](docs/capturas/reportes.png)

## Cómo está hecho

- **Backend:** Java 25, Spring Boot 4 y SQLite, con migraciones de Flyway.
- **Frontend:** Angular 22, TypeScript y Tailwind CSS.
- **Arquitectura:** hexagonal. Las reglas de negocio están en el dominio, sin depender de Spring ni de la base, y tienen pruebas automáticas.

El proyecto empezó por la documentación, que está en `docs/`:

- [Reglas de negocio](docs/especificacion/reglas-de-negocio.md) y requerimientos [funcionales](docs/especificacion/requerimientos-funcionales.md) y [no funcionales](docs/especificacion/requerimientos-no-funcionales.md)
- [Arquitectura](docs/arquitectura/arquitectura.md) y [decisiones](docs/arquitectura/decisiones)
- [Diagrama de clases](docs/diagramas/Diagrama%20de%20clases.pdf) y [modelo de datos](docs/diagramas/bd.pdf)

## Descargarlo

El instalador para Windows está en [Releases](../../releases). Ya incluye Java.

## Probarlo desde el código

Hace falta Java 25 y Node.js. En una terminal:

```bash
cd backend
./mvnw spring-boot:run
```

Y en otra:

```bash
cd frontend
npm install
npx ng serve
```

Después se abre <http://localhost:4200>. Los datos se guardan en la carpeta `SistemaFacturacion` del usuario.

Las pruebas se corren con `./mvnw test` en `backend` y `npx ng test` en `frontend`.
