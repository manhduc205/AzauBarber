package com.manhduc205.azaubarber.repositories;

import com.manhduc205.azaubarber.models.entities.AdminNotification;
import org.springframework.data.jpa.repository.*;
import java.time.Instant;
import java.util.*;

public interface NotificationRepository extends JpaRepository<AdminNotification, Long> {
    List<AdminNotification> findTop21ByUserIdAndIdLessThanOrderByIdDesc(String user, long before);
    List<AdminNotification> findByBookingId(String bookingId);
    long countByUserIdAndReadFalse(String user);
    Optional<AdminNotification> findByIdAndUserId(long id, String user);

    @Modifying
    @Query("update AdminNotification n set n.read=true, n.readAt=:now where n.userId=:user and n.read=false and (:id is null or n.id=:id)")
    int markRead(String user, Long id, Instant now);
}
