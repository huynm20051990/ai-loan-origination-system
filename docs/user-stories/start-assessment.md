# User Story: Start Assessment

**ID:** US-ASSESS-001
**Epic:** Loan Assessment
**Priority:** High
**Status:** Approved
**Date:** 2026-12-22

---

## User Story

**As a** borrower,
**I want to** trigger an automated assessment of my submitted loan application,
**So that** the system can evaluate my eligibility using my identity, credit, employment, financial data, and lending policies — and move my application toward a decision.

---

## Workflow Overview

```
Borrower clicks "Start Assessment" on UI
        ↓
assessment-service called
        ↓ PATCH loan-application-service: status = ASSESSING (receives borrowerProfile with raw SSN)
        ↓
checkIdentity        → Identity Check API
        ↓
pullCreditReport     → Credit Report API
        ↓
fetchEmpHistory      → Employment History API
        ↓
getFinData           → Financial Data API
        ↓
queryLendingPolicies → internal policy store
        ↓
callLLMtoEval(prompt, applicantData, policies) → LLM evaluation
        ↓
        ├── eligible   → PATCH loan-application-service: status = PENDING_APPROVAL
        └── ineligible → PATCH loan-application-service: status = INELIGIBLE + reason
```

---

## Acceptance Criteria

### AC-1: Transition application to ASSESSING
- Given a loan application with status `SUBMITTED`,
- When the borrower triggers "Start Assessment",
- Then assessment-service calls loan-application-service to transition the status to `ASSESSING` and receives the full `borrowerProfile` (including raw SSN) in the response.

### AC-2: Verify applicant identity
- Given the application is in `ASSESSING` status,
- When assessment-service runs `checkIdentity`,
- Then it calls the Identity Check API with the borrower's details and confirms the identity is valid before proceeding.

### AC-3: Pull credit report
- Given identity is verified,
- When assessment-service runs `pullCreditReport`,
- Then it calls the Credit Report API using the borrower's SSN and retrieves the credit report data.

### AC-4: Fetch employment history
- Given the credit report is retrieved,
- When assessment-service runs `fetchEmpHistory`,
- Then it calls the Employment History API and retrieves the borrower's employment records.

### AC-5: Fetch financial data
- Given employment history is retrieved,
- When assessment-service runs `getFinData`,
- Then it calls the Financial Data API and retrieves the borrower's financial information.

### AC-6: Query lending policies
- Given all third-party data is collected,
- When assessment-service runs `queryLendingPolicies`,
- Then it retrieves the applicable lending policies from the internal policy store.

### AC-7: Evaluate with LLM
- Given applicant data and policies are assembled,
- When assessment-service calls `callLLMtoEval(prompt, applicantData, policies)`,
- Then it sends a structured prompt to the LLM and receives a structured eligibility decision with a reason.

  **Prompt structure:**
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

### AC-8: Transition to PENDING_APPROVAL when eligible
- Given the LLM returns `eligible: true`,
- When assessment-service processes the result,
- Then it calls loan-application-service to transition the status to `PENDING_APPROVAL`.

### AC-9: Transition to INELIGIBLE when not eligible
- Given the LLM returns `eligible: false`,
- When assessment-service processes the result,
- Then it calls loan-application-service to transition the status to `INELIGIBLE`, including the LLM-provided reason.

### AC-10: Only borrowers can trigger assessment for their own application
- Given I am logged in as a borrower,
- When I trigger assessment for a loan application that does not belong to me,
- Then the system returns a 403 Forbidden response.

### AC-11: Assessment cannot be triggered for non-SUBMITTED applications
- Given a loan application with any status other than `SUBMITTED`,
- When assessment is triggered,
- Then the system returns a 422 Unprocessable Entity response.

---

## Third-Party APIs

| Step              | API                    | Data Used                        |
|-------------------|------------------------|----------------------------------|
| `checkIdentity`   | Identity Check API     | Full name, DOB, SSN              |
| `pullCreditReport`| Credit Report API      | SSN                              |
| `fetchEmpHistory` | Employment History API | Full name, SSN                   |
| `getFinData`      | Financial Data API     | SSN                              |

---

## Out of Scope

- Manual underwriter override of LLM decision
- Retry logic on third-party API failures (separate story)
- Partial assessment results persistence
- Detailed audit log of each workflow step
- Notification to borrower on assessment completion

---

## Notes

- The SSN is received from loan-application-service only during the `SUBMITTED → ASSESSING` transition and must not be persisted by assessment-service.
- The LLM prompt must be treated as a template — `applicantData` and `policies` are injected at runtime and must never contain secrets beyond what is needed for evaluation.
- Steps are executed sequentially; if any third-party call fails, the workflow should halt and the application status should remain `ASSESSING` until retried.
- assessment-service authenticates to loan-application-service using a Keycloak service account role.

---

## Dependencies

- US-LOAN-001 (Submit Loan Application) — application must exist in `SUBMITTED` status.
- US-LOAN-003 (Update Loan Application Status) — assessment-service must be able to transition status via loan-application-service.
- Identity Check, Credit Report, Employment History, and Financial Data API credentials must be provisioned.
- LLM API key/endpoint must be configured via environment variables.
- assessment-service Keycloak service account must have permission to call loan-application-service status update endpoint.
