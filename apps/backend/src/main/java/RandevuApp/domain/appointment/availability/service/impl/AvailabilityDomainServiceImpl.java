package RandevuApp.domain.appointment.availability.service.impl;

import RandevuApp.domain.appointment.availability.model.TimeSlot;
import RandevuApp.domain.appointment.availability.service.IAvailabilityDomainService;
import RandevuApp.domain.appointment.model.Appointment;
import RandevuApp.domain.appointment.model.AppointmentStatus;
import RandevuApp.domain.appointment.service.IAppointmentDomainService;
import RandevuApp.domain.business.model.BusinessOperatingHour;
import RandevuApp.domain.business.service.IBusinessScheduleDomainService;
import RandevuApp.domain.time_off.model.TimeOff;
import RandevuApp.domain.time_off.service.ITimeOffDomainService;
import RandevuApp.exceptions.client.BusinessClosedException;
import RandevuApp.exceptions.client.ConflictException;
import RandevuApp.exceptions.client.InvalidInputException;
import RandevuApp.exceptions.client.SlotUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AvailabilityDomainServiceImpl implements IAvailabilityDomainService {

    private final IBusinessScheduleDomainService businessScheduleDomainService;
    private final IAppointmentDomainService appointmentDomainService;
    private final ITimeOffDomainService timeOffDomainService;

    private static final int SLOT_INCREMENT_MINUTES =15;

    private static final List<AppointmentStatus> BLOCKING_STATUSES = List.of(
            AppointmentStatus.CONFIRMED,
            AppointmentStatus.PENDING
    );

    @Override
    public List<TimeSlot> getAvailableSlotsForStaff(Long businessId, Long staffId, LocalDate date, int serviceDurationMinutes) {
        if (date == null) {
            throw new InvalidInputException("Tarih boş olamaz.");
        }
        if (serviceDurationMinutes <= 0) {
            throw new InvalidInputException("Hizmet süresi 0'dan büyük olmalıdır.");
        }

        Optional<BusinessOperatingHour> operatingHourOpt = businessScheduleDomainService.getEffectiveOperatingHours(businessId, date);
        if (operatingHourOpt.isEmpty()) {
            return new ArrayList<>();
        }

        BusinessOperatingHour operatingHour = operatingHourOpt.get();

        if (operatingHour.isClosed() || operatingHour.getOpenTime() == null || operatingHour.getCloseTime() == null) {
            return new ArrayList<>();
        }

        LocalDateTime openTime = date.atTime(operatingHour.getOpenTime());
        LocalDateTime closeTime = date.atTime(operatingHour.getCloseTime());

        if (!openTime.isBefore(closeTime)) {
            return new ArrayList<>();
        }

        List<TimeSlot> blockers = getBlockersForStaffAndDate(staffId, openTime, closeTime);

        return calculateGaps(openTime, closeTime, serviceDurationMinutes, blockers);
    }

    private List<TimeSlot> getBlockersForStaffAndDate(Long staffId, LocalDateTime openTime, LocalDateTime closeTime) {
        List<TimeSlot> blockers = new ArrayList<>();

        // TimeOff's
        List<TimeOff> timeOffs = timeOffDomainService.getStaffTimeOffsBetween(staffId, openTime, closeTime);
        for (TimeOff to : timeOffs) {
            blockers.add(new TimeSlot(to.getStartTime(), to.getEndTime()));
        }

        // Appointments
        List<Appointment> appointments = appointmentDomainService.findActiveAppointmentsByStaffAndFrame(
                staffId,
                openTime,
                closeTime,
                BLOCKING_STATUSES
        );
        for (Appointment app : appointments) {
            blockers.add(new TimeSlot(app.getStartTime(), app.getEndTime()));
        }

        return blockers;
    }

    private List<TimeSlot> calculateGaps(LocalDateTime openTime, LocalDateTime closeTime, int duration, List<TimeSlot> blockers) {
        List<TimeSlot> availableSlots = new ArrayList<>();
        LocalDateTime currentSlotStart = openTime;

        while (!currentSlotStart.plusMinutes(duration).isAfter(closeTime)) {

            LocalDateTime currentSlotEnd = currentSlotStart.plusMinutes(duration);

            if (!isOverlapping(currentSlotStart, currentSlotEnd, blockers)) {
                availableSlots.add(new TimeSlot(currentSlotStart, currentSlotEnd));
            }

            currentSlotStart = currentSlotStart.plusMinutes(SLOT_INCREMENT_MINUTES);
        }

        return availableSlots;
    }

    private boolean isOverlapping(LocalDateTime start, LocalDateTime end, List<TimeSlot> blockers) {
        for (TimeSlot blocker : blockers) {
            if (start.isBefore(blocker.endTime()) && end.isAfter(blocker.startTime())) {
                return true;
            }
        }
        return false;
    }


    @Override
    public Map<LocalDate, List<TimeSlot>> getAvailableSlotsForDateRange(Long businessId, Long staffId, LocalDate startDate, LocalDate endDate, int serviceDurationMinutes) {
        if (startDate == null || endDate == null) {
            throw new InvalidInputException("Başlangıç ve bitiş tarihi boş olamaz.");
        }
        if (serviceDurationMinutes <= 0) {
            throw new InvalidInputException("Hizmet süresi 0'dan büyük olmalıdır.");
        }

        Map<LocalDate, List<TimeSlot>> weeklyAvailability = new LinkedHashMap<>();

        if (startDate.isAfter(endDate)) {
            throw new InvalidInputException("Başlangıç tarihi bitiş tarihinden sonra olamaz.");
        }

        LocalDate currentDate = startDate;
        while (!currentDate.isAfter(endDate)) {
            List<TimeSlot> dailySlots = getAvailableSlotsForStaff(businessId, staffId, currentDate, serviceDurationMinutes);
            weeklyAvailability.put(currentDate, dailySlots);
            currentDate = currentDate.plusDays(1);
        }

        return weeklyAvailability;
    }

    @Override
    public void validateSlotAvailability(Long businessId, Long staffId, LocalDateTime requestedStartTime, LocalDateTime requestedEndTime, Long excludeAppointmentId) {
        if (requestedStartTime == null || requestedEndTime == null) {
            throw new InvalidInputException("Randevu başlangıç ve bitiş zamanı boş olamaz.");
        }

        if (!requestedStartTime.isBefore(requestedEndTime)) {
            throw new InvalidInputException("Randevu bitiş zamanı, başlangıç zamanından sonra olmalıdır.");
        }

        LocalDate requestedDate = requestedStartTime.toLocalDate();

        Optional<BusinessOperatingHour> operatingHourOpt = businessScheduleDomainService.getEffectiveOperatingHours(businessId, requestedDate);

        if (operatingHourOpt.isEmpty() || operatingHourOpt.get().isClosed()
                || operatingHourOpt.get().getOpenTime() == null || operatingHourOpt.get().getCloseTime() == null) {
            throw new BusinessClosedException("İşletme bu tarihte kapalıdır.");
        }

        BusinessOperatingHour operatingHour = operatingHourOpt.get();
        LocalDateTime businessOpenTime = requestedDate.atTime(operatingHour.getOpenTime());
        LocalDateTime businessCloseTime = requestedDate.atTime(operatingHour.getCloseTime());

        if (requestedStartTime.isBefore(businessOpenTime) || requestedEndTime.isAfter(businessCloseTime)) {
            throw new SlotUnavailableException("Talep edilen saatler işletmenin çalışma saatleri dışındadır.");
        }

        List<TimeOff> timeOffs = timeOffDomainService.getStaffTimeOffsBetween(staffId, requestedStartTime, requestedEndTime);
        if (!timeOffs.isEmpty()) {
            throw new SlotUnavailableException("Seçilen saatlerde personelin izni veya molası bulunmaktadır.");
        }

        List<Appointment> overlappingAppointments = appointmentDomainService.findConflictingAppointments(
                staffId,
                requestedStartTime,
                requestedEndTime,
                BLOCKING_STATUSES
        );

        for (Appointment appointment : overlappingAppointments) {
            // Reschedule case: if conflicted appointment is a rescheduling appointment, exclude it.
            if (excludeAppointmentId != null && appointment.getId().equals(excludeAppointmentId)) {
                continue;
            }
            throw new ConflictException("Seçilen saatler başka bir müşterinin randevusu ile çakışmaktadır.");
        }
    }
}
