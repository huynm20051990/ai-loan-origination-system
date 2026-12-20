# Delete Real Estate Property

**As a seller, I want to delete a property I have listed so that I can remove properties that are no longer available or were added in error.**

## Rules and Examples

### Rule: Must permanently remove the property when deleted

- **Example:** The one where a seller deletes their own property and it is no longer retrievable from the system.

---

### Rule: Must return 404 when the property does not exist

- **Example:** The one where a seller requests deletion of a non-existent property ID and receives a 404 response.
- **Counter-example:** The one where a valid property ID is provided and the deletion succeeds with 204 No Content.

---

## Resolved decisions (for implementation)

- **HTTP contract:** `DELETE /api/v1/properties/{id}` — 204 No Content on success, 404 Not Found when the property does not exist.
- **Delete type:** Hard delete — no soft delete or archiving.
- **Ownership check:** Deferred to a future story when authentication is implemented.
- **Loan application linkage:** Deferred to a future story when the loan application module is built.
- **Out of scope:** Soft delete/archiving, audit trail, bulk delete, cascading cancellation of linked loan applications, ownership restriction, loan-linkage guard.
