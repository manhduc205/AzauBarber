package com.manhduc205.azaubarber.models.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;
import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PhoneBan {
    @Id
    private String phone;
    private Instant createdAt;
    private String reason;
}
