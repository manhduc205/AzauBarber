package com.manhduc205.azaubarber.models.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
@Getter @Setter
public class AdminNotification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String userId;
    private String bookingId;
    private String title;
    @Column(columnDefinition = "text")
    private String content;
    private String type;
    @Column(name = "is_read")
    private boolean read;
    private Instant readAt;
    private Instant createdAt;
}
