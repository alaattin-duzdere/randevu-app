package RandevuApp.domain.appointment.model;

import RandevuApp.commons.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "appointment_cancellation")
@Getter
@Setter
public class AppointmentCancellation extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;

    @Column(name = "cancelled_at", nullable = false)
    private LocalDateTime cancelledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancelled_by_type", nullable = false, length = 30)
    private CancelledByType cancelledByType;

    @Column(name = "cancelled_by_user_id", nullable = false)
    private Long cancelledByUserId;

    @Column(name = "cancellation_reason", nullable = false, length = 100)
    private String cancellationReason;

    @Column(name = "cancellation_note", length = 500)
    private String cancellationNote;
}

