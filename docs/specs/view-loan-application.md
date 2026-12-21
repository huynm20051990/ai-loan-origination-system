# View Loan Application

**As a borrower, I want to view the details of a loan application I have submitted so that I can track its progress and review the information I provided.**

## Rules and Examples

### Rule: Must return the full application detail when the borrower views their own application by id

The URL uses the internal `id` (primary key UUID). The response includes all fields stored at submission. Only `propertyId` is returned — no cross-service lookup for property address.

- **Example:** The one where borrower requests `GET /api/v1/loan-applications/{id}` for an application they own — response includes id, applicationNumber, fullName, email, phone, dateOfBirth, maskedSsn (`***-**-6789`), propertyId, loanAmount, loanPurpose, status (with value and displayName), and createdAt.
- **Counter-example:** The one where phone and loanPurpose were not provided at submission — they appear as null in the response, all other fields are present.

---

### Rule: Must always mask the SSN in the response — only the last 4 digits shown

The view endpoint reads the pre-masked `maskedSsn` field stored at submission time. The raw SSN is never exposed.

- **Example:** The one where the stored SSN is `123-45-6789` — the response returns `***-**-6789`.

---

### Rule: Must deny access when a borrower attempts to view another borrower's application

Ownership is determined by `borrowerId` — the Keycloak subject ID (UUID) stored on the entity at submission time. The view endpoint compares the JWT subject against `borrowerId`. This requires adding a `borrowerId` column to the entity and populating it during submission.

- **Example:** The one where borrower A (subject `aaa...`) requests an application with `borrowerId` = `bbb...` — the system returns 403 Forbidden.

---

### Rule: Must return 404 when the application id does not exist

- **Example:** The one where the requested id `aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee` does not match any application — the system returns 404 Not Found.

---

## Resolved decisions (for implementation)

- **Ownership identity:** Store Keycloak subject ID as `borrowerId` on the entity at submission time. View matches JWT subject against `borrowerId`.
- **URL identifier:** Internal `id` (primary key UUID), not `applicationNumber`.
- **Property info:** Return `propertyId` only — no cross-service call to property-service.
- **SSN masking:** Read the pre-masked value; raw SSN is never returned.
- **Out of scope:** Editing/withdrawing applications, viewing other borrowers' applications, document attachments, underwriting details, co-borrower support, property address enrichment.
