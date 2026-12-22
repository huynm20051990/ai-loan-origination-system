# Assessment Service

architecture: hexagonal
base-package: com.ai.loan.origination.system.assessment
gradle-module: :microservices:assessment-service
port: 7006

## Domain

Handles loan and property risk assessment, evaluating applicant eligibility and scoring based on financial and property data.

## Package Layout

```
src/main/java/com/ai/loan/origination/system/assessment/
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
        └── config/
```

## Deviations from Project Defaults

None — follows standard hexagonal conventions defined in CLAUDE.md.
