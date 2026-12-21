# Submit Loan Application

**As a borrower, I want to submit a loan application for a property so that I can formally request a mortgage and have it assessed by the lender.**

## Rules and Examples

### Rule: Must accept a loan application when all required fields are provided and set status to SUBMITTED

- **Example:** The one where borrower submits full name "Jane Doe", email "jane@example.com", DOB 1985-03-15, SSN "123-45-6789", property ID (existing), loan amount $350,000.00 — application is saved with status `SUBMITTED` and a UUID application number.
- **Counter-example:** The one where phone and loan purpose are omitted — application is still accepted (they are optional).

---

### Rule: Must reject submission when any required field is missing

| full_name | email | dob | ssn | property_id | loan_amount | Outcome |
|---|---|---|---|---|---|---|
| "Jane Doe" | "jane@example.com" | 1985-03-15 | "123-45-6789" | (exists) | $350,000.00 | accepted |
| blank | "jane@example.com" | 1985-03-15 | "123-45-6789" | (exists) | $350,000.00 | rejected — full_name required |
| "Jane Doe" | blank | 1985-03-15 | "123-45-6789" | (exists) | $350,000.00 | rejected — email required |
| "Jane Doe" | "jane@example.com" | blank | "123-45-6789" | (exists) | $350,000.00 | rejected — dob required |
| "Jane Doe" | "jane@example.com" | 1985-03-15 | blank | (exists) | $350,000.00 | rejected — ssn required |
| "Jane Doe" | "jane@example.com" | 1985-03-15 | "123-45-6789" | (exists) | blank | rejected — loan_amount required |
| "Jane Doe" | "jane@example.com" | 1985-03-15 | "123-45-6789" | blank | $350,000.00 | rejected — property_id required |

---

### Rule: Must validate field formats

| Field | Input | Outcome |
|---|---|---|
| email | "jane@example.com" | accepted |
| email | "not-an-email" | rejected — invalid email format |
| ssn | "123-45-6789" | accepted |
| ssn | "12345" | rejected — must be NNN-NN-NNNN |
| ssn | "123456789" | rejected — dashes required |
| loan_amount | $350,000.00 | accepted |
| loan_amount | $0.00 | rejected — must be positive |
| loan_amount | -$100.00 | rejected — must be positive |

---

### Rule: Must validate that the referenced property exists in the system

- **Example:** The one where property_id references an existing property and the application is accepted.
- **Counter-example:** The one where property_id does not match any property — submission is rejected.

---

### Rule: Must reject submission if borrower already has an active application for the same property

An "active" application has status `SUBMITTED`, `ASSESSING`, or `PENDING_APPROVAL`.

- **Example:** The one where borrower has a `DENIED` or `INELIGIBLE` application for property X and submits a new one — accepted.
- **Counter-example:** The one where borrower has a `SUBMITTED` application for property X and submits another — rejected.

---

### Rule: Must require borrower to be at least 18 years old at submission time

- **Example:** The one where DOB is 2008-06-15 and submission date is 2026-12-21 (age 18) — accepted.
- **Counter-example:** The one where DOB is 2009-01-01 and submission date is 2026-12-21 (age 17) — rejected.

---

### Rule: Must generate a UUID as the application number on successful submission

- **Example:** The one where two applications are submitted and each receives a distinct UUID.

---

### Rule: Must mask SSN in API responses

- **Example:** The one where the application is retrieved and SSN is returned as `***-**-6789`.

---

## Resolved decisions (for implementation)

- **Application number format:** `APP-{year}-{6-char hex}` (e.g. `APP-2026-A3F1C8`) — generated in the domain model using the first 6 characters of a random UUID, uppercased
- **Loan amount limits:** No limits — any positive amount accepted; constraints enforced during underwriting
- **Minimum age:** 18 years old at submission time
- **Duplicate applications:** Rejected if borrower has an active (`SUBMITTED`, `ASSESSING`, or `PENDING_APPROVAL`) application for the same property
- **SSN format:** Strictly `NNN-NN-NNNN` with dashes
- **Out of scope:** Document uploads, credit checks, co-borrower support, editing after submission, post-approval workflows (`PENDING_APPROVAL`, `CLOSED`)
