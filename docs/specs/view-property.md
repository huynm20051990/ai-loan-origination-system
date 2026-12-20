# View Real Estate Property

**As a seller, I want to view the details of a property I have listed so that I can review its information and confirm it is accurate.**

## Rules and Examples

### Rule: Must return all property fields when a valid property ID is provided

- **Example:** The one where a seller requests a property by ID and receives all fields: id, sellerId, address (street, city, state, ZIP, country), property type, usage, year built, asking price, ownership status, bedrooms, bathrooms, square footage, description, and created date.

---

### Rule: Must return 404 when the property does not exist

- **Example:** The one where a seller requests a non-existent property ID and receives a 404 response.
- **Counter-example:** The one where a valid property ID is provided and the property is returned with 200 OK.

---

## Resolved decisions (for implementation)

- **HTTP contract:** `GET /api/v1/properties/{id}` — 200 OK with full property JSON on success, 404 Not Found when the property does not exist.
- **Response fields:** Include `id` and `sellerId` alongside all domain fields.
- **Ownership check:** Deferred to a future story when authentication is implemented (consistent with delete-property spec).
- **Out of scope:** Ownership restriction, viewing other sellers' properties, appraisal details, loan history, photo/document attachments.
