package com.manhduc205.azaubarber.repositories;

import com.manhduc205.azaubarber.models.entities.RegularCustomer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegularCustomerRepository extends JpaRepository<RegularCustomer, String> {
}
