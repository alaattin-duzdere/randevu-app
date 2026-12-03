package RandevuApp.domain.appointment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelAppointmentRequest(
        @NotBlank(message = "Cancellation reason is required")
        @Size(max = 100, message = "Cancellation reason must be at most 100 characters")
        String reason,

        @Size(max = 500, message = "Cancellation note must be at most 500 characters")
        String note
) {
}

