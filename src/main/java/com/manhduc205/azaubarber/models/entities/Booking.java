package com.manhduc205.azaubarber.models.entities;

import com.manhduc205.azaubarber.models.dtos.response.ServiceResponse;
import com.manhduc205.azaubarber.models.enums.BookingStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.*;
import java.util.List;

@Entity
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    private String requestKey;
    private String phone;
    @Column(length = 60)
    private String customerName;
    private String ipHash;
    private Instant createdAt;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private int partySize;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<ServiceResponse> services;
    private long total;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private BookingStatus status;
}
