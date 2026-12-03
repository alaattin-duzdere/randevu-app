package RandevuApp.domain.business.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "business_settings")
@Getter
@Setter
public class BusinessSettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slot_duration_time")
    private Integer slotDurationTime;

    @Column(name = "cancellation_window_hours", nullable = false)
    private Integer cancellationWindowHours = 24;

    // Business ile geri ilişki (Opsiyonel ama önerilir)
    @OneToOne(mappedBy = "businessSettings")
    private Business business;
}