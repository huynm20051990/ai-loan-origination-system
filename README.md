# AI Loan Origination System

A multi-module Spring Boot microservices project for managing the mortgage/loan origination lifecycle. Built with Java 21, Spec-Driven Development (SDD), and a Claude-powered `.claude/` toolchain that enforces test-first workflows and architecture boundaries.

## Documentation

- **User Stories**
  - [Add Property](docs/user-stories/add-property.md) — User story for adding a property
  - [Update Property](docs/user-stories/update-property.md) — User story for updating a property
- **Specifications**
  - [Add Property spec](docs/specs/add-property.md) — Business rules & acceptance criteria for property registration
  - [Update Property spec](docs/specs/update-property.md) — Business rules & acceptance criteria for property updates
- **API**
  - [Add Property API](docs/api/add-property-api.yaml) — OpenAPI 3.0 spec for the property registration endpoint
  - [Update Property API](docs/api/update-property-api.yaml) — OpenAPI 3.0 spec for the property update endpoint

## Agentic AI Workflow

Every feature follows these steps:

1. **Discovery** (`/discover`) — Propose business rules, resolve open questions, save spec to `docs/specs/`.
2. **Acceptance Test** (`/accept`) — Write one failing `@SpringBootTest` + MockMvc test for the next rule.
3. **TDD Inner Loop** (`/tdd`) — RED → GREEN → REFACTOR, one cycle at a time.
4. **Review** (`/review`) — Architecture boundaries, coverage, naming.
5. **Quality Check** (`/quality-check`) — Verify overall quality before committing.
6. **Commit** — Conventional commits on a feature branch; squash merge to `main`.

## Target Checks

| Check | Tool | Gradle task |
|-------|------|-------------|
| Format | Spotless + google-java-format | `spotlessCheck` |
| Lint | Error Prone + Checkstyle (Google checks) | `compileJava`, `checkstyleMain` |
| Types / nulls | javac + NullAway | `compileJava` |
| Unit tests | JUnit 5 + Mockito | `test` |
| Coverage | JaCoCo, line coverage floor | `jacocoTestCoverageVerification` |
| Architecture | ArchUnit | `test` |
| Integration | @SpringBootTest + Testcontainers | `integrationTest` (JVM test suite in `src/integrationTest/java`) |
| Secrets | gitleaks | `check.sh` |

## Tech Stack

| Concern | Technology |
|---------|-----------|
| Language | Java 21 (records, sealed interfaces, pattern matching) |
| Framework | Spring Boot 4.1.0 (Spring Framework 7) |
| Build | Gradle with Kotlin DSL |
| Database | PostgreSQL 16 + pgvector |
| Testing | JUnit 6.1.0 (Jupiter) + AssertJ |
| API Docs | OpenAPI 3.0 / Swagger UI |
| Container | Docker (multi-stage, layered JAR) |
| Orchestration | Docker Compose (local) / AWS ECS Fargate (prod) |
| IaC | Terraform (AWS: ECS, RDS, ALB, ECR) |
