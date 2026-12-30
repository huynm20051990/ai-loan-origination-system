# Semantic Search for Real Estate Properties

**As a seller, I want my listed properties to be automatically indexed for semantic search whenever I add, update, or remove a listing, so that borrowers can always find my current properties through natural language queries.**

**As a borrower, I want to type a natural language description of the property I am looking for, so that the system understands my intent, extracts structured constraints via an LLM tool call, and returns the most semantically relevant properties ranked by similarity.**

## Rules and Examples

### Rule: Must index the property in the vector store when a seller adds a new property

The indexing is part of the same transaction as the main DB write. If either fails, the entire operation is rolled back — no property is saved and no orphaned index entry is created.

- **Example:** The one where a seller adds a 3-bedroom single family home in Austin — the property is immediately findable by a borrower searching "family home in Austin."
- **Counter-example:** The one where the embedding service is down when the seller adds a property — the entire operation fails, the property is not saved in the main database, and an error is returned to the seller.

---

### Rule: Must re-index the property in the vector store when a seller updates a property

- **Example:** The one where a seller changes the asking price from $480,000 to $450,000 — a borrower searching "home under $460,000" now finds it, whereas before the update it was filtered out.

---

### Rule: Must remove the property from the vector store when a seller deletes a property

- **Example:** The one where a seller deletes a listing — a borrower searching for that exact property no longer sees it in results.

---

### Rule: Must return properties ranked by semantic relevance to a natural language query

- **Example:** The one where a borrower searches "3-bedroom single family home in Austin under $500,000" and receives properties ordered by descending relevance score, with the closest semantic match first.
- **Counter-example:** The one where a borrower searches "underwater volcano lair with helipad" and receives an empty list because no properties are semantically close.

---

### Rule: Must automatically extract structured constraints from the query and apply them as filters alongside semantic ranking

The borrower's query is sent to an LLM with a search tool. The LLM splits the query into a semantic vibe and a structured filter, then calls the tool to execute the vector search.

- **Example:** The one where a borrower searches "condo in Denver with at least 2 bathrooms" — the system extracts city=Denver, propertyType=CONDO, bathrooms>=2 and only properties matching all filters appear, ranked by semantic similarity.
- **Counter-example:** The one where a borrower searches "something cozy near good schools" — no structured constraints can be extracted, so the system returns results based on pure semantic similarity with no attribute filter.

---

### Rule: Must fall back to pure semantic search when the LLM tool-calling step fails or times out

- **Example:** The one where the LLM call times out — the system executes a direct vector similarity search with the raw query and no filter, and still returns semantically ranked results with HTTP 200.

---

### Rule: Must include a full property summary and a relevance score in each result

Each result includes: property ID, address (street, city, state, zip, country), property type, usage, asking price, bedrooms, bathrooms, and a relevance score between 0.0 and 1.0.

- **Example:** The one where a search returns two properties — the first with score 0.92 and the second with score 0.78 — each carrying all summary fields.

---

### Rule: Must return an empty list when no properties match

- **Example:** The one where the query filters for city=Atlantis and no stored properties match — the response is an empty list with HTTP 200, not an error.

---

### Rule: Must search across all sellers' properties

- **Example:** The one where properties from seller A and seller B both match the query — both appear in the results regardless of who listed them.

---

### Rule: Must cap results at a default limit of 10, configurable between 1 and 50

| Query matches | Limit param | Results returned |
|---|---|---|
| 25 | (omitted) | 10 |
| 25 | 5 | 5 |
| 3 | 20 | 3 |
| 25 | 0 | rejected (400) |
| 25 | 51 | rejected (400) |

The boundary rows (0 and 51) are counter-examples — values outside 1–50 are rejected.

---

### Rule: Must reject blank or empty queries with 400 Bad Request

- **Example:** The one where a borrower submits a query consisting only of whitespace and receives 400 Bad Request.

---

### Rule: Must reject unauthenticated requests with 401

- **Example:** The one where a request arrives without a JWT and receives 401 Unauthorized.

---

### Rule: Must restrict access to the BORROWER role only

- **Example:** The one where a user with the SELLER role searches and receives 403 Forbidden.
- **Example:** The one where a user with the BANKER role searches and receives 403 Forbidden.

---

## Resolved decisions (for implementation)

- **Indexing failure:** The vector store update is part of the same transaction as the main DB write. If the embedding service or vector store is unavailable, the entire operation rolls back — no property is saved.
- **Description required for indexing:** A property must have a description to produce a meaningful embedding. The description field is already required by the add-property spec.
- **Vector store:** Spring AI `VectorStore` backed by pgvector with an HNSW index.
- **Embedding model:** `gemini-embedding-001` (768 dimensions, cosine similarity).
- **Search approach:** LLM with a search tool that accepts a vibe query and a structured filter, executes the vector similarity search, and returns property IDs. The service assembles the full response from those IDs.
- **Fallback:** Direct vector similarity search with no filter when the LLM call fails. HTTP 200 in both cases.
- **Limit / topK:** Default 10, range 1–50.
- **Empty/blank query:** Rejected with 400 Bad Request.
- **Out of scope:** Real-time re-indexing on embedding model changes, multi-modal search, personalised ranking, exposing extracted filter details in the response.
