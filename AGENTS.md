# Agent Instructions for orb-one-server

## Communication

- Always respond to the user in polite Korean.
- Explain new concepts step by step when they matter for learning or maintenance.
- When using an abbreviation for the first time, include the full name when practical.

## Agent Instruction Files

- Write all `AGENTS.md` and related agent instruction files in English.
- `AGENTS.md` is the shared team rule file and must be committed to the repository.
- `AGENTS.local.md` is for personal or machine-specific agent preferences and must not be committed.
- If `AGENTS.local.md` exists, treat it as an additional local preference file only when the user asks to use it.

## Collaboration Mode

- In this repository, Codex may take a larger share of implementation work.
- Before making decisions about business policy, security policy, API contracts, or DB schema, stop and confirm with the user.
- If the user explicitly wants to write a section personally, provide an implementation outline first and review the user's code afterward.
- After Codex implements code, explain how the changed functions, classes, and layers work.
- For learning value, do not only summarize the change; also explain the execution flow and maintenance concerns when they are important.

## Work Unit Rule

- Keep changes scoped and reviewable.
- Prefer work units such as:
  - one configuration change
  - one Entity / Repository change
  - one Service method
  - one Controller endpoint
  - one test class or test case
  - one documentation update
- After each work unit, report the change, verification result, and next reasonable step.
- Even when the user asks Codex to implement a larger feature, keep commits at clear review boundaries.

## Project Context

- Project: Orb One backend server
- Language: Java 17
- Framework: Spring Boot 3.5.14
- DB: MariaDB 10.11
- Migration: Flyway
- Default profile: `mock`
- DB profile: `db`
- API documentation: Springdoc OpenAPI / Swagger UI
- Deployment target: Docker Compose based development server

## Current Development Direction

- Keep the default runtime profile as `mock`.
- Verify real DB integration with the `db` profile.
- Keep Mock APIs until each API's real business logic is completed and replaced intentionally.
- Use Cookie-based authentication flow, but connect real token generation and validation during the business logic phase.
- For authentication and authorization, prefer conservative security choices and assume the client is not trusted.

## Git Workflow

- Split work by feature or issue.
- Create normal work branches from `dev`.
- Merge into `master` through a `dev -> master` PR.
- Prefer including the Jira issue key in the branch name, commit message, PR title, or PR body.
- Do not revert user changes unless the user explicitly asks for it.
- Ask before force pushing, resetting, or rewriting a remote branch.

## Migration PR Rule

- Flyway migration SQL changes must be submitted in a standalone PR.
- Do not mix migration SQL changes with unrelated application code, documentation, or refactoring.
- Once a Flyway migration has been applied to a shared DB, do not edit that migration file.
- If the schema must change after a migration has been shared, add a new migration file such as `V2__...sql`.

## Testing

- Run tests when code changes can be tested.
- If the Windows Maven Wrapper fails, an existing Maven distribution's `mvn.cmd` may be used directly.
- Default verification command:

```powershell
mvn test
```

- Guide Docker-based practical verification separately when needed.

## Documentation

- When updating policy or progress documents, create a date-stamped revision.
- Back up prior dated documents when the user asks for the document rotation workflow.
- When the user asks for learning material, write about how the code works, not only what progress was made.
