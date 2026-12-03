package RandevuApp.domain.appointment.dto;

import RandevuApp.domain.appointment.model.CancelledByType;

import java.time.LocalDateTime;

public record AppointmentCancellationResponse(
        LocalDateTime cancelledAt,
        CancelledByType cancelledByType,
        Long cancelledByUserId,
        String cancellationReason,
        String cancellationNote
) {
}

