# AI Loan Origination System

A multi-module Spring Boot microservices project for managing the mortgage/loan origination lifecycle. Built with Java 21, Spec-Driven Development (SDD), and a Claude-powered `.claude/` toolchain that enforces test-first workflows and architecture boundaries.

## Documentation

- **User Stories**
  - [Add Property](docs/user-stories/add-property.md) — User story for adding a property
  - [Update Property](docs/user-stories/update-property.md) — User story for updating a property
- **Specifications**
  - [Add Property spec](docs/specs/add-property.md) — Business rules & acceptance criteria for property registration
- **API**
  - [Add Property API](docs/api/add-property-api.yaml) — OpenAPI 3.0 spec for the property registration endpoint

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
