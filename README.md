# Invoicing App

[Español](README.es.md)

A desktop app that helps a freelance professional keep track of client billing: what to invoice each month, who owes money, how much and since when. It runs on a single Windows PC, with no server, and only needs an internet connection to send emails.

It replaces the Excel spreadsheets used by a real client. Every name, amount and screenshot in this repository is made up. The interface, the code and the documentation are in Spanish, because the app was built for a client in Argentina.

![Outstanding balance of a company](docs/capturas/deuda.png)

## Features

- **Invoices and receipts:** creates each month's documents from the services and fees agreed with each company. It does not issue them with ARCA, the Argentine tax agency: it records the ones already issued.
- **Payments:** bank transfers, checks and cash, split across several invoices, with tax withholdings and advance payments.
- **Balances:** what each company owes and when it is due, today or at the close of any past day.
- **Email:** works out which invoice each PDF belongs to and sends them through Gmail.
- **Reports:** balances by company in Excel and PDF, and a list of invoices and receipts in Excel.
- **Backups:** one a day, to the OneDrive folder.

![Reports](docs/capturas/reportes.png)

## How it is built

- **Backend:** Java 25, Spring Boot 4 and SQLite, with Flyway migrations.
- **Frontend:** Angular 22, TypeScript and Tailwind CSS.
- **Architecture:** hexagonal. The business rules live in the domain, which does not depend on Spring or the database, and are covered by automated tests.

The project started with its documentation, which is in `docs/` (in Spanish):

- [Business rules](docs/especificacion/reglas-de-negocio.md), [functional](docs/especificacion/requerimientos-funcionales.md) and [non-functional](docs/especificacion/requerimientos-no-funcionales.md) requirements
- [Architecture](docs/arquitectura/arquitectura.md) and [decision records](docs/arquitectura/decisiones)
- [Class diagram](docs/diagramas/Diagrama%20de%20clases.pdf) and [data model](docs/diagramas/bd.pdf)

## Download

The Windows installer is on the [Releases](../../releases) page. It includes Java.

## Running it from source

You need Java 25 and Node.js. In one terminal:

```bash
cd backend
./mvnw spring-boot:run
```

In another one:

```bash
cd frontend
npm install
npx ng serve
```

Then open <http://localhost:4200>. Data is stored in a `SistemaFacturacion` folder: in `%LOCALAPPDATA%` on Windows, or in your home folder on other systems.

To run the tests, use `./mvnw test` in `backend` and `npx ng test` in `frontend`.
