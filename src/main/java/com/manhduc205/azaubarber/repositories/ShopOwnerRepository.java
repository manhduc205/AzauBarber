package com.manhduc205.azaubarber.repositories;

import com.manhduc205.azaubarber.models.entities.ShopOwner;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopOwnerRepository extends JpaRepository<ShopOwner, String> {
    boolean existsByPhoneAndRevision(String phone, Long revision);
}
