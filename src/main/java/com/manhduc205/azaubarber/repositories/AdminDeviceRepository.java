package com.manhduc205.azaubarber.repositories;

import com.manhduc205.azaubarber.models.entities.AdminDevice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminDeviceRepository extends JpaRepository<AdminDevice, String> {
    void deleteByPhone(String phone);
}
