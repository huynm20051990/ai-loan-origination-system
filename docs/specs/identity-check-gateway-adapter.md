# Identity Check Gateway Adapter

**As assessment-service, I need to verify a borrower's identity via an external Identity Check API so that the workflow can immediately mark ineligible applications where the borrower's identity cannot be confirmed.**

## Rules and Examples

### Rule: Must call the Identity Check API with the borrower's details and return whether identity is confirmed

The adapter fetches the borrower profile from loan-application-service and passes the relevant PII to the external Identity Check API. It returns `true` if the identity is confirmed, `false` if not.

- **Example:** The one where the Identity Check API confirms the borrower's identity — the adapter returns `true`.
- **Counter-example:** The one where the Identity Check API says the identity is not confirmed — the adapter returns `false`.

---

### Rule: Must propagate failures as RuntimeException when the Identity Check API is unreachable or returns 5xx

- **Example:** The one where the Identity Check API times out — the adapter throws `RuntimeException` so the assessment workflow halts.

---

## Resolved decisions (for implementation)

- **Borrower PII source:** The adapter calls `GET /api/v1/loan-applications/{id}` on loan-application-service to retrieve the borrower profile before calling the Identity Check API.
- **Out of scope:** Retry logic, caching of identity results between calls.
