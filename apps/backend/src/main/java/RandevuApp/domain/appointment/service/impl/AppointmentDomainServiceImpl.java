package RandevuApp.domain.appointment.service.impl;

import RandevuApp.commons.util.CurrencyCodeUtil;
import RandevuApp.domain.appointment.model.Appointment;
import RandevuApp.domain.appointment.model.AppointmentStatus;
import RandevuApp.domain.appointment.model.CancelledByType;
import RandevuApp.domain.appointment.model.AppointmentCancellation;
import RandevuApp.domain.appointment.repository.AppointmentRepository;
import RandevuApp.domain.appointment.repository.AppointmentSpecs;
import RandevuApp.domain.appointment.service.IAppointmentDomainService;
import RandevuApp.domain.appointment.service.params.AppointmentFindCriteria;
import RandevuApp.domain.appointment.service.params.CreateAppointmentParams;
import RandevuApp.exceptions.client.ConflictException;
import RandevuApp.exceptions.client.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentDomainServiceImpl implements IAppointmentDomainService {

    private final AppointmentRepository appointmentRepository;

    @Override
    public Page<Appointment> findAppointmentByCriteria(AppointmentFindCriteria criteria, Pageable pageable) {
        Specification<Appointment> spec = AppointmentSpecs.buildSpecification(criteria);

        return appointmentRepository.findAll(spec, pageable);
    }

    @Override
    public boolean existsByCriteria(AppointmentFindCriteria criteria) {
        Specification<Appointment> spec = AppointmentSpecs.buildSpecification(criteria);
        return appointmentRepository.exists(spec);
    }

    @Override
    public Appointment createEntity(CreateAppointmentParams params) {
        Appointment appointment = new Appointment();

        appointment.setUser(params.user());
        appointment.setBusiness(params.business());
        appointment.setStaff(params.staff());
        appointment.setService(params.service());

        appointment.setStartTime(params.startTime());
        appointment.setEndTime(params.endTime());

        appointment.setCustomerName(params.customerName());
        appointment.setCustomerLastName(params.customerLastName());
        appointment.setCustomerPhone(params.customerPhone());

        appointment.setTimeZone(params.timeZone());

        appointment.setPrice(params.service().getPrice());
        appointment.setCurrency(CurrencyCodeUtil.normalizeOrDefault(params.service().getCurrency()));

        appointment.setAppointmentStatus(AppointmentStatus.PENDING); // default status for appointment

        return appointment;
    }

    @Override
    public void transitionStatus(Appointment appointment, AppointmentStatus newStatus) {
        //TODO: Bu metoda zaman ayır
        AppointmentStatus currentStatus = appointment.getAppointmentStatus();

        if (currentStatus == newStatus) {
            return;
        }

        switch (currentStatus) {
            case PENDING:
                if (newStatus != AppointmentStatus.CONFIRMED &&
                        newStatus != AppointmentStatus.REJECTED &&
                        newStatus != AppointmentStatus.CANCELLED) {
                    throwIllegalState(currentStatus, newStatus);
                }
                break;

            case CONFIRMED:
                if (newStatus != AppointmentStatus.COMPLETED &&
                        newStatus != AppointmentStatus.CANCELLED) {
                    throwIllegalState(currentStatus, newStatus);
                }
                break;

            case COMPLETED:
            case CANCELLED:
            case REJECTED:
                throw new ConflictException(
                        "Randevu kalıcı '" + currentStatus + "' statüsündeyken, '" + newStatus + "' yapılamaz."
                );
        }

        appointment.setAppointmentStatus(newStatus);
    }

    private void throwIllegalState(AppointmentStatus current, AppointmentStatus target) {
        throw new ConflictException("'" + current + "' statüsündeki bir randevu '" + target + "' statüsüne geçirilemez.");
    }

    @Override
    public void reschedule(Appointment appointment, LocalDateTime newStartTime, LocalDateTime newEndTime) {
        //TODO: Bu metoda zaman ayır
        appointment.setStartTime(newStartTime);
        appointment.setEndTime(newEndTime);

        if (appointment.getAppointmentStatus() == AppointmentStatus.CONFIRMED) {
            appointment.setAppointmentStatus(AppointmentStatus.PENDING);
        }
    }

    @Override
    public Appointment save(Appointment appointment) {
        return appointmentRepository.save(appointment);
    }

    @Override
    public Appointment getById(Long appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "id", appointmentId));
    }

    @Override
    public List<Appointment> findActiveAppointmentsByStaffAndFrame(Long staffId, LocalDateTime openTime, LocalDateTime closeTime, List<AppointmentStatus> activeStatuses) {
        return appointmentRepository.findActiveAppointmentsByStaffAndFrame(staffId, openTime, closeTime, activeStatuses);
    }

    @Override
    public List<Appointment> findConflictingAppointments(Long staffId, LocalDateTime requestedStartTime, LocalDateTime requestedEndTime, List<AppointmentStatus> activeStatuses) {
        return appointmentRepository.findConflictingAppointments(staffId, requestedStartTime, requestedEndTime, activeStatuses);
    }

    @Override
    public void cancel(Appointment appointment, Long cancelledByUserId, CancelledByType cancelledByType,
                       String cancellationReason, String cancellationNote) {
        transitionStatus(appointment, AppointmentStatus.CANCELLED);

        AppointmentCancellation cancellation = appointment.getCancellation();
        if (cancellation == null) {
            cancellation = new AppointmentCancellation();
            cancellation.setAppointment(appointment);
            appointment.setCancellation(cancellation);
        }

        cancellation.setCancelledAt(LocalDateTime.now());
        cancellation.setCancelledByType(cancelledByType);
        cancellation.setCancelledByUserId(cancelledByUserId);
        cancellation.setCancellationReason(cancellationReason);
        cancellation.setCancellationNote(cancellationNote);
    }
}
