-- =============================================================================
-- BusinessBillingProfile Partial Unique Index
-- =============================================================================
-- BusinessBillingProfile extends BaseEntity (@SQLRestriction("is_deleted = false")).
-- A full UNIQUE constraint on business_id would block recreating a profile after
-- soft-deletion. This partial unique index enforces at most one active (non-deleted)
-- billing profile per business_id per ADR-0004.
-- =============================================================================

CREATE UNIQUE INDEX IF NOT EXISTS idx_business_billing_profile_active_business
    ON business_billing_profiles (business_id)
    WHERE is_deleted = false;
