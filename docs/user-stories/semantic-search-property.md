# User Story: Semantic Search for Real Estate Properties

**ID:** US-PROP-006
**Epic:** Property Management
**Priority:** Medium
**Status:** Approved
**Date:** 2026-12-25

---

## User Story

**As a** seller,
**I want** my listed properties to be automatically indexed for semantic search whenever I add, update, or remove a listing,
**So that** borrowers can always find my current properties through natural language queries.

**As a** borrower,
**I want to** type a natural language description of the property I am looking for,
**So that** the system automatically understands my intent, extracts any structured constraints I mentioned (like price, bedrooms, or location), and returns the most semantically relevant properties.

---

## Acceptance Criteria

### AC-1: Keep the vector index in sync with the property catalogue
- Given a seller adds a property,
- Then the system stores the property's embedding and metadata in the vector store so it is immediately findable by borrowers.
- Given a seller updates a property,
- Then the existing vector store entry is replaced with the new embedding and updated metadata.
- Given a seller deletes a property,
- Then the vector store entry is removed so it no longer appears in search results.

### AC-2: Search by natural language query only
- Given I am logged in as a borrower,
- When I submit a natural language description such as *"3-bedroom single family home in Austin under $500,000"*,
- Then the system returns a ranked list of properties whose attributes semantically match my description, ordered by descending relevance score.
- I do not need to supply a separate filter — the system interprets my full input.

### AC-3: System automatically extracts structured constraints from the query
- Given my natural language input contains structured constraints (e.g. bedrooms, price range, city, property type),
- When the system processes my query,
- Then it automatically extracts those constraints and uses them to filter results precisely — in addition to semantic similarity ranking.
- When no constraints can be extracted, the system falls back to pure semantic search with no attribute filter applied.

### AC-4: Each result includes a full property summary and a relevance score
- Given a search query returns results,
- Then each result includes:
  - Property ID
  - Property address
  - Property type and usage
  - Asking price
  - Number of bedrooms and bathrooms
  - A relevance score (0.0–1.0) indicating semantic closeness to the query

### AC-5: Return an empty list when nothing matches
- Given a query whose extracted filter or semantic similarity matches no stored properties,
- When the search is executed,
- Then the system returns an empty list — not an error.

### AC-6: All listed properties are searchable regardless of seller
- Given properties from multiple sellers are listed in the system,
- When a borrower performs a semantic search,
- Then results may include properties from any seller — the search is not scoped to a single seller's portfolio.

### AC-7: Limit the number of results returned
- Given a broad query that could match many properties,
- When results are returned without an explicit limit,
- Then at most 10 results are returned by default.
- When a `limit` parameter is provided (1–50), that value is used instead.

### AC-8: Reject unauthenticated requests
- Given a request arrives without a valid JWT,
- Then the system returns 401 Unauthorized.

### AC-9: Restrict access to the BORROWER role only
- Given a user with a SELLER or BANKER role submits a search,
- Then the system returns 403 Forbidden.

---

## Out of Scope

- Sellers searching other sellers' properties
- Real-time re-indexing on embedding model changes (e.g. model upgrades requiring a full re-embed)
- Multi-modal search (images, floor plans)
- Personalised ranking based on borrower history
- Exposing the extracted filter to the borrower in the response

---

## Notes

- **Indexing:** The vector index is updated synchronously as part of each write operation — add, update, or delete. All property fields are stored as metadata alongside the embedding so they can be used for structured filtering at search time.
- **Search approach:** The borrower's natural language query is sent to an LLM together with a search tool. The LLM decides how to split the query into a semantic vibe component and a structured filter, then calls the tool to execute the vector similarity search. The tool returns matching property IDs; the service assembles the full response from those IDs.
- **Fallback:** If the LLM call fails or times out, the system falls back to a direct vector similarity search using the raw query with no filter applied. The borrower still receives results.
- **Vector store:** Spring AI `VectorStore` backed by pgvector with an HNSW index.
- **Embedding model:** `gemini-embedding-001` (768 dimensions, cosine similarity).
- The similarity threshold and default result limit are configuration concerns, not business rules.
- Semantic search complements (does not replace) the existing list-properties endpoint (US-PROP-005).

---

## Dependencies

- US-PROP-001 (Add Real Estate Property) — properties must exist and be indexed before they can be searched.
- Google AI API key must be available to the property-service at runtime (for both `gemini-embedding-001` embeddings and the LLM extraction step).
- A pgvector-enabled PostgreSQL instance must be provisioned.
