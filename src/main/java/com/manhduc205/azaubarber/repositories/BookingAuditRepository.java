package com.manhduc205.azaubarber.repositories;

import com.manhduc205.azaubarber.models.entities.BookingAudit;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import java.time.Instant;

public interface BookingAuditRepository extends JpaRepository<BookingAudit, Long> {
    long countByPhoneAndIpHashIsNotNullAndCreatedAtAfter(String phone, Instant since);
    long countByIpHashAndCreatedAtAfter(String ipHash, Instant since);

    @Query("""
           select a from BookingAudit a
           where (:phone = '' or a.phone like concat(:phone, '%'))
             and (:warnings = false or a.warning = true)
           order by a.id desc
           """)
    Page<BookingAudit> search(String phone, boolean warnings, Pageable pageable);
}
