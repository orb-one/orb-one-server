# Agent Instructions for orb-one-server

## Communication

- Always respond in polite Korean.
- Write all agent instruction files in English.

## Collaboration

- Codex may implement code in this repository.
- Confirm with the user before deciding business policy, security policy, API contracts, or DB schema.
- Explain important code changes after implementation.

## Git

- Create work branches from `dev`.
- Keep feature or issue work in separate branches.
- Use Jira issue keys in branch names, commits, or PRs when available.
- Do not rewrite remote branches without user confirmation.

## Migration

- Submit Flyway migration SQL changes in standalone PRs.
- Do not mix migration SQL with unrelated code, docs, or refactoring.
- Do not edit migrations already applied to shared DBs; add a new migration instead.

## Project

- Java 17
- Spring Boot 3.5.14
- MariaDB 10.11
- Flyway
- Default profile: `mock`
- DB profile: `db`

## Local Rules

- Put personal agent preferences in `AGENTS.local.md`.
- Do not commit `AGENTS.local.md`.
