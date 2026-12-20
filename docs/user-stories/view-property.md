# User Story: View Real Estate Property

**ID:** US-PROP-004  
**Epic:** Property Management  
**Priority:** High  
**Status:** Approved  
**Date:** 2026-12-20

---

## User Story

**As a** seller,  
**I want to** view the details of a property I have listed,  
**So that** I can review its information and confirm it is accurate.

---

## Acceptance Criteria

### AC-1: Access property detail
- Given I am logged in as a seller,
- When I navigate to the **My Properties** section and select a property,
- Then I should see the full details of that property.

### AC-2: Display all property fields
- Given I am viewing a property,
- When the detail page loads,
- Then the following fields should be displayed:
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

### AC-3: Restrict view to own properties
- Given I am logged in as a seller,
- When I attempt to view a property that belongs to another seller,
- Then the system should return an error and deny access.

### AC-4: Return not found for non-existent property
- Given I attempt to view a property that does not exist,
- When the request is processed,
- Then the system should return a 404 Not Found response.

---

## Out of Scope

- Viewing properties listed by other sellers
- Appraisal or valuation details
- Loan application history linked to the property
- Photo or document attachments

---

## Notes

- Only the seller who originally listed the property may view it via this endpoint.
- The response should reflect the latest saved state of the property.

---

## Dependencies

- US-PROP-001 (Add Real Estate Property) must be implemented — a property must exist before it can be viewed.
- Seller must have a registered and verified account.
