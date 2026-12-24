-- =============================================================================
-- PlanEntitlement Partial Unique Index
-- =============================================================================
-- PlanEntitlement extends BaseEntity (soft-deleted via is_deleted = true).
-- A standard UNIQUE constraint on (plan_id, entitlement_key) would collide
-- when an Admin removes an entitlement and later re-adds the same key.
-- This partial unique index enforces uniqueness among active rows only.
-- =============================================================================

CREATE UNIQUE INDEX IF NOT EXISTS idx_plan_entitlement_plan_key_active
    ON plan_entitlements (plan_id, entitlement_key)
    WHERE is_deleted = false;
