# List Real Estate Properties

**As a seller, I want to see a list of all properties I have listed so that I can get an overview of my property portfolio.**

## Rules and Examples

### Rule: Must return all properties belonging to the seller

Each item returns the same fields as the view-property endpoint (US-PROP-004): id, sellerId, address, property type, usage, year built, asking price, ownership status, bedrooms, bathrooms, square footage, description, and created date.

- **Example:** The one where a seller with two listed properties requests their list and receives both properties with all fields.
- **Counter-example:** The one where a seller with no listed properties requests their list and receives an empty list (not an error).

---

## Resolved decisions (for implementation)

- **HTTP contract:** `GET /api/v1/sellers/{sellerId}/properties` — 200 OK with a JSON array on success (may be empty).
- **Response fields:** Each item uses the same `PropertyResponse` as view-property (all fields).
- **Seller isolation:** Deferred to a future story when authentication is implemented (consistent with view-property and delete-property specs).
- **Out of scope:** Pagination, sorting, filtering, search, seller isolation/auth check.
