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
- `docs/Elicitación/`: original elicitation materials and workflow references.
  - `descripción de necesidades.docx`: original statement of needs and context for the specification.
  - Excel workbooks: reference material for existing accounting workflows. Only billing-related information is in scope; expense-management sections are not part of this application unless explicitly requested.
- `docs/diagramas/`: class diagrams and their PDF exports.
- `backend/`: Spring Boot application.
- `frontend/`: Angular application.
- `.idea/`: IDE project settings.

Keep frontend and backend responsibilities separate. Do not move business logic into Angular or make the frontend responsible for database access.

Do not modify requirements, existing diagrams, or reference documents unless the task explicitly requests it. Treat them as documentation and sources of requirements, not as files to regenerate automatically.

When creating or changing files, follow the existing project structure. Do not introduce additional top-level modules or projects without explaining why they are necessary.

## Architecture and Design Principles

### General Guidelines

- Prefer simple, maintainable solutions over unnecessary abstraction.
- Follow separation of concerns, high cohesion, and low coupling.
- Keep business rules independent of presentation, persistence, and external services.
- Use dependency injection through Spring where appropriate.
- Prefer constructor injection over field injection.
- Avoid duplicating business rules across controllers, services, and frontend components.
- Do not introduce a new framework, library, architectural layer, or design pattern without a concrete reason.

### Backend

Organize the backend into clear responsibilities:

- **Controllers:** expose REST endpoints, validate request structure, and translate HTTP requests and responses.
- **Application services:** coordinate use cases and transactions.
- **Domain model:** represent business concepts and enforce business invariants.
- **Repositories:** abstract data access.
- **Infrastructure and integrations:** implement persistence, PDF processing, email communication, and other external dependencies.

Controllers must not contain business logic or directly access repositories when an application service should coordinate the operation.

Use DTOs for API requests and responses. Do not expose persistence entities directly as API contracts.

Use appropriate transaction boundaries, especially for operations involving multiple related records, such as registering an invoice and its payments.

### Frontend

- Use Angular and TypeScript consistently.
- Use Tailwind CSS for styling.
- Keep components focused on presentation and user interaction.
- Put API communication in Angular services.
- Avoid implementing business rules in components.
- Reuse components when doing so improves consistency and maintainability.
- Keep forms, validation feedback, navigation, and loading/error states consistent across the application.

### Database and Persistence

- Use SQLite as the local database.
- Keep database access behind repository abstractions.
- Choose and configure the persistence technology based on SQLite compatibility and project needs. Do not assume every Hibernate configuration works identically with PostgreSQL.
- Use database migrations or another explicit, versioned schema-management strategy.
- Store monetary values using a representation that avoids floating-point precision errors, such as integer minor units or an appropriate decimal type.
- Use transactions for operations that must succeed or fail as a whole.
- Do not store PDF files as database blobs by default. Store documents in the local filesystem and persist their metadata and paths in the database.
- Consider referential integrity, backups, database recovery, and consistency between database records and stored files.

### Local Execution and Deployment

During development:

- Run Angular independently using the Angular CLI.
- Run Spring Boot independently using Maven.
- Configure the development environment so Angular can communicate with the backend API.

For production:

- Compile Angular and package its generated files as Spring Boot static resources.
- Serve the frontend and REST API from the same Spring Boot application.
- Bind the application to `127.0.0.1` by default. Do not expose the application to the local network or Internet unless explicitly requested.
- Use a single local HTTP port in production.
- Provide a convenient Windows startup mechanism and a controlled shutdown mechanism.
- Do not assume closing the browser automatically stops the backend process.
- Evaluate `jpackage` or an equivalent packaging approach for distributing the application with its required Java runtime.

Do not introduce Docker or a separate production web server unless a concrete requirement justifies it.

## Object-Oriented Design and SOLID

Apply object-oriented principles where they improve the design:

- **Encapsulation:** protect object state and enforce valid transitions.
- **Abstraction:** expose meaningful contracts and hide implementation details.
- **Inheritance:** use only when there is a genuine subtype relationship.
- **Polymorphism:** use when alternative implementations or behaviors are needed.
- **Composition:** prefer composition over inheritance when appropriate.

Follow SOLID principles:

- **SRP:** each class should have a clear responsibility.
- **OCP:** allow extension without unnecessary modification of stable code.
- **LSP:** implementations must respect the contracts of their abstractions.
- **ISP:** avoid forcing classes to depend on methods they do not need.
- **DIP:** high-level business logic should depend on abstractions rather than infrastructure details.

Do not apply these principles mechanically. Avoid excessive interfaces, wrappers, abstractions, and indirection when they do not solve a real problem.

## Design Patterns

Use design patterns only when they address an actual design problem.

Patterns that may be useful include:

- **Strategy:** alternative calculation or business policies, such as different price-increase behaviors.
- **Factory Method / Factory:** creation of different payment types or other objects when construction logic warrants it.
- **Adapter:** integration with external email providers or other services.
- **Observer:** notification of relevant events when multiple parts of the application need to react independently.
- **State:** objects whose behavior changes according to their lifecycle or status, if that complexity is justified.
- **Facade:** simplified access to a subsystem when several operations need to be coordinated.
- **Repository:** abstraction of persistence.
- **Dependency Injection:** management of dependencies through Spring.

Before introducing a pattern, explain the problem it solves and why a simpler alternative is insufficient. Do not force patterns into the design merely to demonstrate their use.

## Security and Reliability

- Keep the backend accessible only from the local machine by default.
- Validate all data received through the REST API.
- Handle errors consistently and avoid exposing stack traces or sensitive information to the frontend.
- Do not store credentials, tokens, or secrets in the repository.
- Ensure database operations and file operations handle failures safely.
- Implement a backup and recovery strategy for both the SQLite database and associated documents.
- Avoid destructive operations without explicit confirmation and appropriate safeguards.

## Working Guidelines for AI Agents

- Before implementing a feature, read the relevant RF, its acceptance criteria, and the referenced RN alongside the existing code and related diagrams. Use the original elicitation materials for context.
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

## Language and Naming

- Use Spanish for user-facing interface text, validation messages, and business terminology.
- Use English for source-code identifiers, class names, methods, variables, packages, and technical documentation unless the existing project establishes a different convention.
- Preserve accents and correct Spanish terminology in requirements and user-facing text.
- Use meaningful, consistent names across the frontend, backend, API, and domain model.
- Keep API contracts explicit and consistent.

## Git and Commits

- Use concise commit messages with a conventional prefix, followed by a short description.
- Preserve the existing `docs:` prefix convention for documentation-only changes.
- Choose other prefixes according to the type of change, such as `feat:`, `fix:`, `refactor:`, `test:`, and `chore:`.
- Before committing, review `git status --short` and `git diff`.
- Do not include IDE files, generated build artifacts, local databases, credentials, or temporary files unless explicitly required.
- In pull requests, explain the purpose, affected areas, relevant business requirements, and validation performed.
