package com.manhduc205.azaubarber.models.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.*;

@Entity
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingAudit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant createdAt;
    private String phone;
    private String ipHash;
    private String action;
    private String detail;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private boolean warning;
    private int phoneAttempts;
    private int ipAttempts;
}
