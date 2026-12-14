package com.manhduc205.azaubarber.models.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

@Entity
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ServicePackage {
    @Id
    private String id;
    private String name;
    private String description;
    private long price;
    private Long maxPrice;
    private Long childPrice;
    private int durationMinutes;
    private int sortOrder;
    private boolean active;
}
