-- =============================================================================
-- PlanPriceProviderMapping Partial Unique Index
-- =============================================================================
-- Standard (non-discounted) plan price mappings store discount_signature = NULL.
-- Because PostgreSQL treats NULL values as distinct in standard UNIQUE
-- constraints, this partial unique index enforces at most one base mapping per
-- (plan_price_id, billing_provider) when discount_signature IS NULL.
-- =============================================================================

CREATE UNIQUE INDEX IF NOT EXISTS idx_plan_price_provider_mapping_base
    ON plan_price_provider_mappings (plan_price_id, billing_provider)
    WHERE discount_signature IS NULL;
