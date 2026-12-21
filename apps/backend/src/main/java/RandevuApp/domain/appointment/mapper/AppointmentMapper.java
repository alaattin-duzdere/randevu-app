package RandevuApp.domain.appointment.mapper;

import RandevuApp.commons.util.CurrencyCodeUtil;
import RandevuApp.domain.appointment.dto.AppointmentCancellationResponse;
import RandevuApp.domain.appointment.dto.AppointmentResponse;
import RandevuApp.domain.appointment.model.Appointment;
import RandevuApp.domain.appointment.model.AppointmentCancellation;
import org.springframework.stereotype.Component;

@Component
public class AppointmentMapper {

    public AppointmentResponse mapToResponse(Appointment appointment) {
        AppointmentCancellation cancellation = appointment.getCancellation();
        AppointmentCancellationResponse cancellationResponse = cancellation == null ? null
                : new AppointmentCancellationResponse(
                cancellation.getCancelledAt(),
                cancellation.getCancelledByType(),
                cancellation.getCancelledByUserId(),
                cancellation.getCancellationReason(),
                cancellation.getCancellationNote()
        );

        return new AppointmentResponse(
                appointment.getId(),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getPrice(),
                CurrencyCodeUtil.normalizeOrDefault(appointment.getCurrency()),
                appointment.getAppointmentStatus(),
                appointment.getBusiness() != null ? appointment.getBusiness().getId() : null,
                appointment.getBusiness() != null ? appointment.getBusiness().getName() : null,
                appointment.getStaff() != null ? appointment.getStaff().getId() : null,
                appointment.getStaff() != null ? appointment.getStaff().getName() : null,
                appointment.getService() != null ? appointment.getService().getId() : null,
                appointment.getService() != null ? appointment.getService().getName() : null,
                appointment.getCustomerName(),
                appointment.getCustomerLastName(),
                appointment.getCustomerPhone(),
                cancellationResponse
        );
    }
}
