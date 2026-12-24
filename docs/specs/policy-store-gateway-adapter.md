# Policy Store Gateway Adapter

**As assessment-service, I need to retrieve active lending policies from an internal policy store so that the LLM underwriter can evaluate applicant data against the current policy set.**

## Rules and Examples

### Rule: Must return all currently active lending policies as a list of human-readable statements

Policies are plain-language rules (e.g. "Maximum debt-to-income ratio: 43%") that the LLM receives verbatim as part of its prompt. The adapter reads from an internal source and returns them as a `List<String>`.

- **Example:** The one where the policy store contains active policies — the adapter returns a non-empty list of policy statements.
- **Counter-example:** The one where no policies are configured — the adapter returns an empty list (the LLM receives no policy constraints).

---

### Rule: Must propagate failures as RuntimeException when the policy store is unreachable

- **Example:** The one where the policy store database is unavailable — the adapter throws `RuntimeException` so the assessment workflow halts.

---

## Resolved decisions (for implementation)

- **Policy source:** Policies are stored as rows in the assessment-service's own PostgreSQL database, in a `lending_policy` table with an `active` flag.
- **Out of scope:** Policy versioning, per-product policy sets, effective date filtering.
