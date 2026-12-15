package com.manhduc205.azaubarber.models.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminDevice {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    private String phone;
    private Long revision;
    private String publicKey;

    public AdminDevice(ShopOwner owner, String publicKey) {
        phone = owner.getPhone();
        revision = owner.getRevision();
        this.publicKey = publicKey;
    }
}
