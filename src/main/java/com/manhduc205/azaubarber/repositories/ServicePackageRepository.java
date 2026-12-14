package com.manhduc205.azaubarber.repositories;

import com.manhduc205.azaubarber.models.entities.ServicePackage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServicePackageRepository extends JpaRepository<ServicePackage, String> {
    List<ServicePackage> findAllByOrderBySortOrderAscIdAsc();
}
