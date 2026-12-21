package RandevuApp.domain.appointment.model;

import RandevuApp.commons.model.BaseEntity;
import RandevuApp.commons.util.CurrencyCodeUtil;
import RandevuApp.domain.business.model.Business;
import RandevuApp.domain.service_offering.model.ServiceOffering;
import RandevuApp.domain.staff.model.Staff;
import RandevuApp.domain.user.model.User;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
@EqualsAndHashCode(callSuper = true)
public class Appointment extends BaseEntity {

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "time_zone", nullable = false)
    private String timeZone;

    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 3, columnDefinition = "varchar(3) default 'TRY'")
    private String currency = CurrencyCodeUtil.DEFAULT_CURRENCY;

    @Enumerated(EnumType.STRING)
    @Column(name = "appointment_status")
    private AppointmentStatus appointmentStatus;

    @OneToOne(mappedBy = "appointment", cascade = CascadeType.ALL,
            fetch = FetchType.LAZY, optional = true, orphanRemoval = true)
    private AppointmentCancellation cancellation;

    // Relations
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id")
    private ServiceOffering service;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id")
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "staff_id")
    private Staff staff;

    // SNAPSHOT Fields
    @Column(name = "customer_name_snapshot")
    private String customerName;

    @Column(name = "customer_last_name_snapshot")
    private String customerLastName;

    @Column(name = "customer_phone_snapshot")
    private String customerPhone;
}
