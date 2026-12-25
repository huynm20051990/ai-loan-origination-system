# User Story: Semantic Search for Real Estate Properties

**ID:** US-PROP-006
**Epic:** Property Management
**Priority:** Medium
**Status:** Approved
**Date:** 2026-12-25

---

## User Story

**As a** borrower,
**I want to** type a natural language description of the property I am looking for,
**So that** the system automatically understands my intent, extracts any structured constraints I mentioned (like price, bedrooms, or location), and returns the most semantically relevant properties.

---

## Acceptance Criteria

### AC-1: Search by natural language query only
- Given I am logged in as a borrower,
- When I submit a natural language description such as *"3-bedroom single family home in Austin under $500,000"*,
- Then the system returns a ranked list of properties whose attributes semantically match my description, ordered by descending relevance score.
- I do not need to supply a separate filter — the system interprets my full input.

### AC-2: System automatically extracts structured constraints from the query
- Given my natural language input contains structured constraints (e.g. bedrooms, price range, city, property type),
- When the system processes my query,
- Then it automatically extracts those constraints and uses them to filter results precisely — in addition to semantic similarity ranking.
- When no constraints can be extracted, the system falls back to pure semantic search with no attribute filter applied.

### AC-3: Each result includes a full property summary and a relevance score
- Given a search query returns results,
- Then each result includes:
  - Property ID
  - Property address
  - Property type and usage
  - Asking price
  - Number of bedrooms and bathrooms
  - A relevance score (0.0–1.0) indicating semantic closeness to the query

### AC-4: Return an empty list when nothing matches
- Given a query whose extracted filter or semantic similarity matches no stored properties,
- When the search is executed,
- Then the system returns an empty list — not an error.

### AC-5: All listed properties are searchable regardless of seller
- Given properties from multiple sellers are listed in the system,
- When a borrower performs a semantic search,
- Then results may include properties from any seller — the search is not scoped to a single seller's portfolio.

### AC-6: Limit the number of results returned
- Given a broad query that could match many properties,
- When results are returned without an explicit limit,
- Then at most 10 results are returned by default.
- When a `limit` parameter is provided (1–50), that value is used instead.

### AC-7: Reject unauthenticated requests
- Given a request arrives without a valid JWT,
- Then the system returns 401 Unauthorized.

### AC-8: Restrict access to the BORROWER role only
- Given a user with a SELLER or BANKER role submits a search,
- Then the system returns 403 Forbidden.

---

## Out of Scope

- Sellers searching other sellers' properties
- Real-time re-indexing of embeddings on every property update (eventual consistency is acceptable)
- Multi-modal search (images, floor plans)
- Personalised ranking based on borrower history
- Exposing the extracted filter to the borrower in the response

---

## Notes

- Embeddings are computed from a concatenation of all meaningful property fields: address, type, usage, bedrooms, bathrooms, asking price, description, square footage, year built, ownership status.
- Embedding model: `gemini-embedding-001` (768 dimensions, cosine similarity), stored in pgvector with an HNSW index.
- An LLM extraction step (model TBD) parses the raw natural language input into a semantic query string and a structured filter expression before the vector search is executed.
- Filterable fields that the extraction step may produce: `city`, `state`, `propertyType`, `usage`, `bedrooms`, `bathrooms`, `askingPrice`. Supported operators: `==`, `!=`, `>`, `>=`, `<`, `<=`, `in [...]`, `&&`, `||`.
- The similarity threshold and default result limit are configuration concerns, not business rules.
- Semantic search complements (does not replace) the existing list-properties endpoint (US-PROP-005).

---

## Dependencies

- US-PROP-001 (Add Real Estate Property) — properties must exist and be indexed before they can be searched.
- Google AI API key must be available to the property-service at runtime (for both `gemini-embedding-001` embeddings and the LLM extraction step).
- A pgvector-enabled PostgreSQL instance must be provisioned.
