# User Story: List Real Estate Properties

**ID:** US-PROP-005  
**Epic:** Property Management  
**Priority:** Medium  
**Status:** Approved  
**Date:** 2026-12-20

---

## User Story

**As a** seller,  
**I want to** see a list of all properties I have listed,  
**So that** I can get an overview of my property portfolio.

---

## Acceptance Criteria

### AC-1: Retrieve all properties for a seller
- Given I am logged in as a seller,
- When I navigate to the **My Properties** section,
- Then I should see a list of all properties I have listed.

### AC-2: Display summary fields for each property
- Given I am viewing my property list,
- When the list loads,
- Then each property in the list should display:
  - Property ID
  - Property address (street, city, state, ZIP, country)
  - Property type (e.g., Single Family, Condo, Multi-Family, Commercial)
  - Property usage (Primary Residence, Investment)
  - Asking price
  - Number of bedrooms
  - Number of bathrooms
  - Created date

### AC-3: Return an empty list when the seller has no properties
- Given I am logged in as a seller with no listed properties,
- When I request my property list,
- Then the system should return an empty list (not an error).

### AC-4: Restrict list to own properties
- Given I am logged in as a seller,
- When I request the property list,
- Then the system should return only properties belonging to me, not those of other sellers.

---

## Out of Scope

- Pagination or sorting of the property list
- Filtering by property type, usage, or price range
- Search functionality
- Viewing properties listed by other sellers

---

## Notes

- Only properties belonging to the requesting seller are returned.
- The list may be empty if the seller has not yet added any properties.
- Each item in the list returns the same fields as the view-property endpoint (US-PROP-004).

---

## Dependencies

- US-PROP-001 (Add Real Estate Property) must be implemented — properties must exist before they can be listed.
- Seller must have a registered and verified account.
