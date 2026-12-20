# User Story: Delete Real Estate Property

**ID:** US-PROP-003  
**Epic:** Property Management  
**Priority:** Medium  
**Status:** Approved  
**Date:** 2026-12-20

---

## User Story

**As a** seller,  
**I want to** delete a property I have listed,  
**So that** I can remove properties that are no longer available or were added in error.

---

## Acceptance Criteria

### AC-1: Access delete option
- Given I am logged in as a seller,
- When I navigate to the **My Properties** section and select a property,
- Then I should see an option to delete that property.

### AC-2: Confirm deletion
- Given I click "Delete Property",
- When a confirmation prompt appears,
- Then I must explicitly confirm before the deletion is carried out.

### AC-3: Successfully delete property
- Given I confirm the deletion,
- When the request is processed,
- Then the property should be permanently removed from the system and no longer visible in my property listings.

### AC-4: Restrict deletion to own properties
- Given I am logged in as a seller,
- When I attempt to delete a property that belongs to another seller,
- Then the system should return an error and deny the deletion.

### AC-5: Prevent deletion of property linked to an active loan application
- Given a property is linked to an active loan application,
- When I attempt to delete that property,
- Then the system should reject the request and display an informative error message explaining why deletion is not allowed.

### AC-6: Return not found for non-existent property
- Given I attempt to delete a property that does not exist,
- When the request is processed,
- Then the system should return a 404 Not Found response.

---

## Out of Scope

- Soft delete / archiving of properties (hard delete only)
- Audit trail of deleted properties
- Bulk delete of multiple properties in one request
- Cascading cancellation of linked loan applications

---

## Notes

- Only the seller who originally listed the property may delete it.
- Deletion is permanent; there is no undo or recovery mechanism.
- A property linked to any active loan application must not be deleted until the application is closed or withdrawn.

---

## Dependencies

- US-PROP-001 (Add Real Estate Property) must be implemented — a property must exist before it can be deleted.
- Seller must have a registered and verified account.
