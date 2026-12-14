package com.manhduc205.azaubarber.models.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class ShopOwner {
    @Id
    private String phone;
    private String passwordHash;
    @Version
    private Long revision;
}
