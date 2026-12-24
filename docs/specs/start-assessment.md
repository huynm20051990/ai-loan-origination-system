# Start Assessment

**As a borrower, I want to trigger an automated assessment of my submitted loan application so that the system can evaluate my eligibility and move my application toward a decision.**

## Rules and Examples

### Rule: Must only accept assessment requests for applications in SUBMITTED or ASSESSING status

The borrower can trigger assessment for SUBMITTED (first attempt) or ASSESSING (retry after a previous failure).

| Current Status | Outcome |
|---|---|
| SUBMITTED | Workflow begins, transitions to ASSESSING |
| ASSESSING | Workflow restarts from the beginning (retry) |
| PENDING_APPROVAL | Rejected — 422 |
| INELIGIBLE | Rejected — 422 |
| APPROVED | Rejected — 422 |
| DENIED | Rejected — 422 |

The ASSESSING row is the retry path — it allows re-trigger after a third-party or LLM failure.

---

### Rule: Must only allow the borrower who owns the application to trigger assessment

- **Example:** The one where borrower Alice triggers assessment on her own application and the workflow begins.
- **Counter-example:** The one where borrower Bob triggers assessment on Alice's application and receives a 403 Forbidden.

---

### Rule: Must transition the application to ASSESSING before gathering data

- **Example:** The one where assessment-service calls loan-application-service to set status to ASSESSING and receives the full borrower profile including the raw SSN.

---

### Rule: Must verify applicant identity first and immediately mark INELIGIBLE if identity check fails

- **Example:** The one where the Identity Check API confirms the borrower's identity and the workflow proceeds to credit report.
- **Counter-example:** The one where the Identity Check API says the identity is not confirmed and the application is immediately transitioned to INELIGIBLE with reason "Identity verification failed" — remaining APIs and LLM are skipped.

---

### Rule: Must gather credit report, employment history, and financial data in sequence after identity is verified

| Step | API | Key Input |
|---|---|---|
| pullCreditReport | Credit Report API | SSN |
| fetchEmpHistory | Employment History API | full name, SSN |
| getFinData | Financial Data API | SSN |

- **Example:** The one where all three APIs return successfully and the workflow proceeds to policy lookup.
- **Counter-example:** The one where the Employment History API returns an error and the workflow halts — application remains ASSESSING.

---

### Rule: Must query lending policies from the internal policy store after all third-party data is collected

- **Example:** The one where applicable lending policies are retrieved successfully after credit, employment, and financial data are gathered.

---

### Rule: Must send a structured prompt to the LLM containing applicant data and policies and receive a structured decision

Prompt structure:
```
You are an underwriter.
---
Applicant Data:
{ <identity, credit, employment, financial data> }
---
Policies:
{ <lending policies> }
---
Output:
{ "eligible": true|false, "reason": "<explanation>" }
```

- **Example:** The one where the LLM returns `{ "eligible": true, "reason": "All criteria met" }` and the response is parsed successfully.
- **Counter-example:** The one where the LLM returns invalid JSON and the workflow halts — application remains ASSESSING.

---

### Rule: Must transition to PENDING_APPROVAL when the LLM returns eligible

- **Example:** The one where the LLM returns `eligible: true` and assessment-service calls loan-application-service to set status to PENDING_APPROVAL.

---

### Rule: Must transition to INELIGIBLE with the LLM-provided reason when the LLM returns ineligible

- **Example:** The one where the LLM returns `eligible: false, reason: "Debt-to-income ratio exceeds 43% policy limit"` and the application is moved to INELIGIBLE with that reason.

---

### Rule: Must persist all gathered third-party data and the LLM result to assessment-service's database

- **Example:** The one where the credit report, employment history, financial data, and LLM decision are all saved to the assessment-service database after the workflow completes.
- **Counter-example:** The one where the workflow halts at the Financial Data API step and only the data gathered so far (identity, credit, employment) is persisted — the assessment record is incomplete.

---

### Rule: Must not persist the borrower's SSN in assessment-service

- **Example:** The one where the SSN is used in-memory for third-party API calls and is not written to the assessment-service database.

---

### Rule: Must halt the workflow and leave the application in ASSESSING status if any third-party API call fails or the LLM response is unparseable

- **Example:** The one where the Credit Report API times out and the workflow stops — application stays ASSESSING, no status transition occurs.
- **Example:** The one where the LLM returns a malformed response and the workflow stops — application stays ASSESSING.

---

## Resolved decisions (for implementation)

- **Identity verification failure:** Immediate INELIGIBLE — skip remaining APIs and LLM.
- **LLM unparseable response:** Halt as error — leave application in ASSESSING, allow retry.
- **Third-party data persistence:** Persist all gathered data (credit, employment, financial) and LLM result to assessment-service's database. SSN excluded.
- **Re-trigger from ASSESSING:** Allowed — borrower can retry after a previous failure with no cooldown.
- **Out of scope:** Manual underwriter override, automatic retry logic on API failures, partial result display to borrower, audit log of each workflow step, notifications.
