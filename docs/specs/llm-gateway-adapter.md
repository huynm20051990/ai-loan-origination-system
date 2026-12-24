# LLM Gateway Adapter

**As assessment-service, I need to send a structured underwriting prompt to an LLM and parse its eligibility decision so that the assessment workflow can determine whether a loan application is eligible or ineligible.**

## Rules and Examples

### Rule: Must send a structured prompt containing applicant data and policies and return a parsed LlmDecision

The adapter constructs a prompt from the gathered credit report, employment history, financial data, and lending policies, calls the LLM API, and parses the JSON response into an `LlmDecision`.

Prompt structure:
```
You are an underwriter.
---
Applicant Data:
{ creditScore, totalDebt, openAccounts, currentEmployer, yearsEmployed,
  annualSalary, monthlyIncome, monthlyExpenses, assets }
---
Policies:
{ <lending policies> }
---
Output JSON only:
{ "eligible": true|false, "reason": "<explanation>" }
```

- **Example:** The one where the LLM returns `{ "eligible": true, "reason": "All criteria met" }` — the adapter returns `LlmDecision(true, "All criteria met")`.
- **Example:** The one where the LLM returns `{ "eligible": false, "reason": "Debt-to-income ratio exceeds 43% policy limit" }` — the adapter returns `LlmDecision(false, "Debt-to-income ratio exceeds 43% policy limit")`.

---

### Rule: Must throw RuntimeException when the LLM response cannot be parsed into a valid decision

- **Example:** The one where the LLM returns plain text instead of JSON — the adapter throws `RuntimeException` so the workflow halts and the application stays in ASSESSING status.
- **Example:** The one where the LLM returns JSON missing the `eligible` field — the adapter throws `RuntimeException`.

---

### Rule: Must propagate failures as RuntimeException when the LLM API is unreachable or returns 5xx

- **Example:** The one where the LLM API times out — the adapter throws `RuntimeException` so the assessment workflow halts.

---

## Resolved decisions (for implementation)

- **LLM provider:** Determined at implementation time — the adapter is provider-agnostic at the port level. The concrete implementation targets a configurable LLM endpoint (e.g. OpenAI, Anthropic, AWS Bedrock).
- **Response format:** The adapter instructs the LLM to output only valid JSON matching `{ "eligible": boolean, "reason": string }`. Any deviation is treated as a parse failure.
- **Out of scope:** Prompt versioning, token budget management, model fallback, streaming responses.
