# Credit Report Gateway Adapter

**As assessment-service, I need to pull a borrower's credit report from an external Credit Report API so that the LLM underwriter has credit score, total debt, and open accounts to evaluate eligibility.**

## Rules and Examples

### Rule: Must call the Credit Report API with the borrower's SSN and return a CreditReport

The adapter fetches the borrower profile from loan-application-service to obtain the SSN, then calls the external Credit Report API. It maps the response to the `CreditReport` domain record.

- **Example:** The one where the Credit Report API returns a valid report — the adapter returns `CreditReport` with creditScore, totalDebt, and openAccounts populated.
- **Counter-example:** The one where the borrower has no credit history — the adapter throws `RuntimeException` so the workflow halts.

---

### Rule: Must propagate failures as RuntimeException when the Credit Report API is unreachable or returns 5xx

- **Example:** The one where the Credit Report API times out — the adapter throws `RuntimeException` so the assessment workflow halts and the application stays in ASSESSING status.

---

## Resolved decisions (for implementation)

- **Borrower PII source:** The adapter calls `GET /api/v1/loan-applications/{id}` on loan-application-service to retrieve the borrower's SSN before calling the Credit Report API.
- **Out of scope:** Retry logic, credit freeze handling, multiple bureau fallback.
