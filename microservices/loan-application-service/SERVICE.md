# Loan Application Service

architecture: hexagonal
base-package: com.ai.loan.origination.system.loan.application
gradle-module: :microservices:loan-application-service
port: 7005

## Domain

Loan application bounded context. Handles the creation, submission, and lifecycle management of mortgage loan applications during the origination process.

## Package Layout

```
src/main/java/com/ai/loan/origination/system/loan/application/
├── application/
│   ├── port/
│   │   ├── input/          ← Primary ports (input use-case interfaces)
│   │   └── output/         ← Secondary ports (output interfaces)
│   └── service/            ← Use case implementations
├── domain/
│   ├── model/              ← Domain entities / aggregates
│   ├── exception/          ← Domain-specific exceptions
│   └── vo/                 ← Value Objects
└── infrastructure/
    ├── input/
    │   ├── rest/           ← REST controllers
    │   └── config/
    └── output/
        ├── persistence/    ← Repositories, JPA entities
        ├── http/           ← HTTP client adapters (e.g. PropertyLookupHttpAdapter)
        └── config/
```

## Deviations from Project Defaults

None — follows standard hexagonal conventions defined in CLAUDE.md.
