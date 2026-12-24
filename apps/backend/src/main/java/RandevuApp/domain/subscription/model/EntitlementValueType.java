package RandevuApp.domain.subscription.model;

public enum EntitlementValueType {
    CAPACITY,
    PERIODIC_QUOTA,
    BOOLEAN;

    public boolean isNumeric() {
        return this == CAPACITY || this == PERIODIC_QUOTA;
    }
}
