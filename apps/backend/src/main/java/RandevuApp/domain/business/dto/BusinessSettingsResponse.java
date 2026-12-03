package RandevuApp.domain.business.dto;

public record BusinessSettingsResponse(
        Integer slotDurationTime,
        Integer cancellationWindowHours,
        Long businessId
) {}
