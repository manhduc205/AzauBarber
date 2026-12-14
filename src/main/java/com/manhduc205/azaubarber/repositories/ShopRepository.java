package com.manhduc205.azaubarber.repositories;

import com.manhduc205.azaubarber.models.entities.Shop;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface ShopRepository extends JpaRepository<Shop, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Shop s where s.id = 1")
    Shop lockShop();

    default Shop current() {
        return findById(1).orElseThrow();
    }
}
