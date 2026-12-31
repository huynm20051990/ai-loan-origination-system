# AI Loan Origination System — [aihomefund.com](https://aihomefund.com/)

Bringing AI to the mortgage process — from intelligent property search to automated loan assessment — built on Java 21 and Spring Boot microservices with role-based workflows for bankers, sellers, and buyers.

Engineered end-to-end with a spec-driven, TDD workflow and a custom Claude Code-powered harness, demonstrating not just what to ship, but how to ship it with discipline and quality.

## Engineering Workflow

1. **Discovery** (`/discover`) — Propose business rules, resolve open questions, save spec to `docs/specs/`.
2. **Acceptance Test** (`/accept`) — Write one failing `@SpringBootTest` + MockMvc test for the next rule.
3. **TDD Inner Loop** (`/tdd`) — RED → GREEN → REFACTOR, one cycle at a time.
4. **Review** (`/review`) — Architecture boundaries, coverage, naming.
5. **Quality Check** (`/quality-check`) — Verify overall quality before committing.
   - Spec compliance — rules traced to acceptance tests
   - Architecture boundaries — layered and hexagonal rules enforced via ArchUnit
   - Mutation analysis — PIT mutation testing to verify test suite strength
6. **Commit** — Conventional commits on a feature branch; squash merge to `main`.

## Quality Pipeline

| Check | Tool | Gradle task |
|-------|------|-------------|
| Format | Spotless + google-java-format | `spotlessCheck` |
| Lint | Error Prone + Checkstyle (Google checks) | `compileJava`, `checkstyleMain` |
| Tests | JUnit 6 + AssertJ, JaCoCo, ArchUnit, @SpringBootTest + Testcontainers | `test`, `jacocoTestCoverageVerification` |
| Secrets | gitleaks | `check.sh` |
| CI | GitHub Actions | `.github/workflows/` |

## Tech Stack

| Concern | Technology |
|---------|-----------|
| Language | Java 21 (records, sealed interfaces, pattern matching) |
| Framework | Spring Boot 4.1.0 (Spring Framework 7) |
| AI | Google Gemini (semantic search, constraint extraction) |
| Database | PostgreSQL 16 + pgvector |
| Testing | JUnit 6.1.0 (Jupiter) + AssertJ, Mockito, Testcontainers, JaCoCo, ArchUnit |
| API Docs | OpenAPI 3.0 / Swagger UI |
| Container | Docker (multi-stage, layered JAR) |
| Cloud | AWS EC2 |
| IaC | Terraform |
| Build | Gradle with Kotlin DSL |
