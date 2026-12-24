# Employment History Gateway Adapter

**As assessment-service, I need to retrieve a borrower's employment history from an external Employment History API so that the LLM underwriter has current employer, years employed, and annual salary to evaluate eligibility.**

## Rules and Examples

### Rule: Must call the Employment History API with the borrower's SSN and full name and return an EmploymentHistory

The adapter fetches the borrower profile from loan-application-service to obtain the SSN and full name, then calls the external Employment History API. It maps the response to the `EmploymentHistory` domain record.

- **Example:** The one where the Employment History API returns a valid record — the adapter returns `EmploymentHistory` with currentEmployer, yearsEmployed, and annualSalary populated.
- **Counter-example:** The one where the borrower has no verifiable employment record — the adapter throws `RuntimeException` so the workflow halts.

---

### Rule: Must propagate failures as RuntimeException when the Employment History API is unreachable or returns 5xx

- **Example:** The one where the Employment History API times out — the adapter throws `RuntimeException` so the assessment workflow halts and the application stays in ASSESSING status.

---

## Resolved decisions (for implementation)

- **Borrower PII source:** The adapter calls `GET /api/v1/loan-applications/{id}` on loan-application-service to retrieve the borrower's SSN and full name before calling the Employment History API.
- **Out of scope:** Retry logic, self-employment handling, multiple employer history.
