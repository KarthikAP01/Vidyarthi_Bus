# Security Specification for V-Bus

## Data Invariants
1. A user can only modify their own profile.
2. Only drivers or admins can update bus locations.
3. Every user must have a valid role upon creation.
4. Timestamps must match server time.

## The Dirty Dozen Payloads (Rejection Targets)
1. **Identity Spoofing**: Attempt to create a user profile with a different `uid` than `auth.uid`.
2. **Role Escalation**: Attempt to update own role to `admin`.
3. **Ghost Field**: Adding `isVerified: true` to a bus document.
4. **Invalid Bus ID**: Using a 1MB string as `busId`.
5. **Orphaned Bus**: Creating a bus update without being an authenticated driver.
6. **Timeline Fraud**: Setting `updatedAt` to a future date manually.
7. **Cross-User Leak**: Passenger trying to list all user emails.
8. **Public PII**: Non-admin user trying to read another user's email.
9. **Invalid Lat/Lng**: Setting latitude to 900.
10. **State Shortcut**: Changing bus status directly to 'active' without proper validation.
11. **Malicious ID**: Creating document with ID `../../etc/passwd`.
12. **Bulk Delete**: Attempting to delete all buses as a passenger.

## Test Runner
(Tests will be implemented in `firestore.rules.test.ts` during development phase)
