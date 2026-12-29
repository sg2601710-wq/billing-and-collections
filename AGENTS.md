# Repository Guidelines

## Project Overview

This repository contains the documentation and source code for **Sistema de Facturación**, a local billing management application for a single user on Windows.

The system manages companies, invoices, payments, payment methods, banks, scheduled and occasional price increases, PDF documents, and email-related operations.

The application will use a **monolithic architecture with a separate frontend and backend during development**:

- **Frontend:** Angular with TypeScript and Tailwind CSS.
- **Backend:** Java with Spring Boot.
- **Communication:** REST API over HTTP.
- **Database:** SQLite, stored locally on the user's computer.
- **Build tools:** Angular CLI and Maven.
- **Production delivery:** Spring Boot serves the compiled Angular application as static resources. The application runs as a single local process and is accessed through the user's browser.
- **Target operating system:** Windows.

This is a single-user, local application. Do not introduce remote hosting, multi-user infrastructure, distributed systems, or unnecessary deployment complexity unless explicitly requested.

Internet access is available but must not be required for core local operations such as managing companies, invoices, payments, and records. Operations that depend on external services, such as sending or receiving emails, may require connectivity.

## Project Structure

The repository contains requirements, design materials, and application source code.

- `docs/especificacion/`: business rules and functional requirements.
  - `reglas-de-negocio.md`: documented business rules, identified by RN.
  - `requerimientos-funcionales.md`: expected behavior, acceptance criteria, related rules, pending decisions, and discrepancies, organized by RF. Check the approval status recorded in the document.
  - `requerimientos-no-funcionales.md`: usability, performance, integrity, security, and operational requirements with verifiable criteria and pending decisions, organized by RNF.
- `docs/Elicitación/` (private repository only): the client's original statement of needs, real signature, and Excel workbooks. Only billing-related information is in scope; expense-management sections are not part of this application unless explicitly requested.
- `herramientas/` (private repository only): `publicar.py` generates the public copy.
- `docs/arquitectura/`: architecture and decision records. Read `arquitectura.md` before creating or changing backend code.
  - `arquitectura.md`: layers, allowed dependencies, folder structure, and pending definitions.
  - `decisiones/`: one record per decision, with its status, alternatives, and consequences.
- `docs/diagramas/`: class diagrams and their PDF exports.
- `backend/`: Spring Boot application.
- `frontend/`: Angular application.
- `instalador/` and `.github/workflows/`: options and pipeline that build the Windows installer.

Keep frontend and backend responsibilities separate. Do not move business logic into Angular or make the frontend responsible for database access.

Do not modify requirements, existing diagrams, or reference documents unless the task explicitly requests it. Treat them as documentation and sources of requirements, not as files to regenerate automatically.

When creating or changing files, follow the existing project structure. Do not introduce additional top-level modules or projects without explaining why they are necessary.

Work happens in the private repository. The public one is generated from it with `python3 herramientas/publicar.py` and must never be edited directly. Outside `docs/Elicitación/` and `herramientas/`, never add real companies, people, CUITs, email addresses, amounts, or client documents to code, tests, documentation, screenshots, or commit messages. Use invented examples.

## Working Guidelines for AI Agents

- Before implementing a feature, read the relevant RF, its acceptance criteria, and the referenced RN alongside the existing code and related diagrams.
- Respect the approval status of the specification and its pending decisions. If an unresolved discrepancy affects the task, identify the relevant RF and RN and clarify the intended behavior before implementing that part.
- For broad or ambiguous tasks, first summarize the understanding of the requirement and identify unresolved questions.
- For architectural decisions, explain alternatives and trade-offs before making significant changes.
- Prefer incremental implementation over large, unrelated changes.
- Do not rewrite working code or restructure modules without a concrete justification.
- Do not add dependencies without explaining their purpose.
- Keep documentation and code consistent when requirements or architectural decisions change.
- Update tests when modifying business behavior.
- Preserve existing user changes. Do not overwrite or discard work that is not part of the requested task.
- Do not modify unrelated files.
