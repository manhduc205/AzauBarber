package com.manhduc205.azaubarber.models.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "device_tokens")
@Getter @Setter
public class DeviceToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String userId;
    private String deviceId;
    @Column(columnDefinition = "text")
    private String token;
    private String tokenHash;
    private String deviceType;
    @Column(name = "is_active")
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
