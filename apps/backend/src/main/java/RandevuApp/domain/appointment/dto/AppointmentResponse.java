package RandevuApp.domain.appointment.dto;

import RandevuApp.domain.appointment.model.AppointmentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AppointmentResponse(
        Long id,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BigDecimal price,
        String currency,
        AppointmentStatus appointmentStatus,
        Long businessId,
        String businessName,
        Long staffId,
        String staffName,
        Long serviceId,
        String serviceName,
        String customerName,
        String customerLastName,
        String customerPhone,
        AppointmentCancellationResponse cancellation
) {
}
