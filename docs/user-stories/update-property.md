# User Story: Update Real Estate Property

**ID:** US-PROP-002  
**Epic:** Property Management  
**Priority:** High  
**Status:** Approved  
**Date:** 2026-12-17

---

## User Story

**As a** seller,  
**I want to** update the details of a property I have already listed,  
**So that** I can keep the information accurate and reflect any changes before or during the loan application process.

---

## Acceptance Criteria

### AC-1: Access property edit
- Given I am logged in as a seller,
- When I navigate to the **My Properties** section and select a property,
- Then I should see an option to edit that property.

### AC-2: Pre-fill existing details
- Given I open the edit form for a property,
- When the form loads,
- Then all existing property fields should be pre-filled with the current saved values.

### AC-3: Edit property details
- Given the edit form is open,
- When I update one or more fields,
- Then I should be able to modify:
  - Property address (street, city, state, ZIP, country)
  - Property type (e.g., Single Family, Condo, Multi-Family, Commercial)
  - Property usage (Primary Residence, Secondary Residence, Investment)
  - Year built
  - Asking price
  - Current ownership status (Owned outright, Mortgaged)
  - Number of bedrooms
  - Number of bathrooms
  - Total square footage
  - Property description

### AC-4: Validate updated fields
- Given I submit the updated form,
- When any required field is blank or invalid (e.g., year built in the future, non-positive asking price),
- Then the system should display inline validation errors and prevent submission.

### AC-5: Save and confirm update
- Given all fields are valid,
- When I click "Save",
- Then the property record should be updated and the changes should be immediately visible in my property listings.

### AC-6: Restrict edits to own properties
- Given I am logged in as a seller,
- When I attempt to edit a property that belongs to another seller,
- Then the system should return an error and deny the update.

---

## Out of Scope

- Property appraisal and re-valuation workflow
- Document re-upload for title deeds or appraisal reports
- Audit trail / history of previous property values
- Partial (PATCH) update — full replacement of editable fields only

---

## Notes

- Only the seller who originally listed the property may edit it.
- Updating a property that is already linked to an active loan application may be restricted in a future story.
- Asking price entered by the seller is not a formal appraisal; valuation is handled separately by the lender.

---

## Dependencies

- US-PROP-001 (Add Real Estate Property) must be implemented — a property must exist before it can be updated.
- Seller must have a registered and verified account.
