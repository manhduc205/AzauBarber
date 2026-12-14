package com.manhduc205.azaubarber.repositories;

import com.manhduc205.azaubarber.models.entities.DeviceToken;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {
    Optional<DeviceToken> findByUserIdAndDeviceId(String user, String device);
    Optional<DeviceToken> findByTokenHash(String hash);
    List<DeviceToken> findByUserIdAndActiveTrue(String user);
    boolean existsByIdAndTokenHashAndActiveTrue(long id, String hash);

    @Transactional @Modifying
    @Query("update DeviceToken d set d.active=false, d.updatedAt=:now where d.userId=:user and (:device is null or d.deviceId=:device)")
    void disable(String user, String device, Instant now);

    @Transactional @Modifying
    @Query("update DeviceToken d set d.active=false, d.updatedAt=:now where d.id=:id and d.tokenHash=:hash")
    void expire(long id, String hash, Instant now);
}
