# Financial Data Gateway Adapter

**As assessment-service, I need to retrieve a borrower's financial data from an external Financial Data API so that the LLM underwriter has monthly income, monthly expenses, and assets to evaluate eligibility.**

## Rules and Examples

### Rule: Must call the Financial Data API with the borrower's SSN and return FinancialData

The adapter fetches the borrower profile from loan-application-service to obtain the SSN, then calls the external Financial Data API. It maps the response to the `FinancialData` domain record.

- **Example:** The one where the Financial Data API returns a valid record — the adapter returns `FinancialData` with monthlyIncome, monthlyExpenses, and assets populated.
- **Counter-example:** The one where the borrower has no linked financial accounts — the adapter throws `RuntimeException` so the workflow halts.

---

### Rule: Must propagate failures as RuntimeException when the Financial Data API is unreachable or returns 5xx

- **Example:** The one where the Financial Data API times out — the adapter throws `RuntimeException` so the assessment workflow halts and the application stays in ASSESSING status.

---

## Resolved decisions (for implementation)

- **Borrower PII source:** The adapter calls `GET /api/v1/loan-applications/{id}` on loan-application-service to retrieve the borrower's SSN before calling the Financial Data API.
- **Out of scope:** Retry logic, manual income verification fallback, multiple account aggregation.
