package RandevuApp.domain.subscription.model;

import lombok.Getter;

@Getter
public enum EntitlementKey {
    MAX_STAFF(EntitlementValueType.CAPACITY),
    MAX_SERVICE_OFFERINGS(EntitlementValueType.CAPACITY),
    MONTHLY_REMINDER_SMS(EntitlementValueType.PERIODIC_QUOTA),
    MONTHLY_APPOINTMENTS(EntitlementValueType.PERIODIC_QUOTA);

    private final EntitlementValueType valueType;

    EntitlementKey(EntitlementValueType valueType) {
        this.valueType = valueType;
    }
}
