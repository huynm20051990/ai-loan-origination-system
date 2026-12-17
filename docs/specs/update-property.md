# Update Real Estate Property

**As a seller, I want to update the details of a property I have already listed so that I can keep the information accurate and reflect any changes before or during the loan application process.**

## Rules and Examples

### Rule: Must accept a full replacement of all editable fields when the property exists and the seller owns it

- **Example:** The one where seller S1 updates their property's asking price from $450,000 to $500,000 and all other fields remain valid — the property is updated and the new values are returned.
- **Counter-example:** The one where the property ID does not exist — rejected with a not-found error.

---

### Rule: Must apply the same field validation as add-property

Reuses validation rules from add-property.md: all editable fields are required, property type and usage must match configured enums, asking price must be positive, and year built must not be in the future.

| Field | Invalid value | Outcome |
|---|---|---|
| Asking price | $0.00 | rejected |
| Asking price | -$10,000.00 | rejected |
| Year built | 2027 | rejected |
| Property type | Houseboat | rejected |
| Description | (blank) | rejected |

$0.00 boundary — zero is not a valid asking price. 2027 boundary — a year beyond the current year (2026) is rejected.

---

### Rule: Must reject an update when the seller does not own the property

Returns 403 Forbidden. The seller ID is immutable and cannot be changed after creation.

- **Example:** The one where seller S2 attempts to update a property belonging to seller S1 — rejected with 403.

---

### Rule: Must use full replacement semantics (PUT, not PATCH)

All editable fields must be provided on every update. `sellerId` is excluded from the update payload (immutable). The property is identified by `propertyId` in the URL path: `PUT /properties/{propertyId}`.

- **Example:** The one where a seller submits an update with all editable fields populated — accepted and updated values are returned.
- **Counter-example:** The one where a seller omits the description field — rejected as a missing required field.

---

## Resolved decisions (for implementation)

- **Seller ID:** Immutable after creation — not included in the update payload.
- **Lookup key:** `propertyId` in the URL path (`PUT /properties/{propertyId}`).
- **Ownership error:** 403 Forbidden (not 404) when the requesting seller does not own the property.
- **Update semantics:** Full replacement (PUT) — all editable fields required on every call.
- **Out of scope:** Partial (PATCH) updates, audit trail / history of previous values, property appraisal and re-valuation, document re-upload, properties linked to an active loan application.
