package com.manhduc205.azaubarber.repositories;

import com.manhduc205.azaubarber.models.entities.Booking;
import com.manhduc205.azaubarber.models.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, String> {

    Optional<Booking> findByRequestKey(String key);
    List<Booking> findByAppointmentDateAndStatusNot(LocalDate date, BookingStatus status);
    List<Booking> findByAppointmentDateOrderByStartTimeAsc(LocalDate date);
    List<Booking> findByPhoneOrderByAppointmentDateDescStartTimeDesc(String phone);
    long countByPhoneAndCreatedAtAfter(String phone, Instant since);

    @Query("select distinct b.phone from Booking b where b.ipHash = :ip and b.createdAt > :since")
    List<String> recentPhones(String ip, Instant since);

    @Query(value = """
            SELECT COUNT(*) AS bookings,
                   COUNT(DISTINCT CASE WHEN status <> 'CANCELLED' THEN phone END) AS customers,
                   COALESCE(SUM(CASE WHEN status <> 'CANCELLED' THEN party_size ELSE 0 END), 0) AS guests,
                   COUNT(CASE WHEN status = 'CONFIRMED' THEN 1 END) AS confirmed,
                   COUNT(CASE WHEN status = 'COMPLETED' THEN 1 END) AS completed,
                   COUNT(CASE WHEN status = 'CANCELLED' THEN 1 END) AS cancelled,
                   COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN total ELSE 0 END), 0) AS revenue,
                   COALESCE(SUM(CASE WHEN status <> 'CANCELLED' THEN total ELSE 0 END), 0) AS projectedRevenue
              FROM booking WHERE appointment_date >= :start AND appointment_date < :end
            """, nativeQuery = true)
    Summary summarize(LocalDate start, LocalDate end);

    @Query("""
           select b.appointmentDate as appointmentDate, b.phone as phone,
                  b.partySize as partySize, b.status as status
           from Booking b where b.appointmentDate >= :start and b.appointmentDate < :end
           """)
    List<ChartRow> chartRows(LocalDate start, LocalDate end);

    interface ChartRow {
        LocalDate getAppointmentDate();
        String getPhone();
        int getPartySize();
        BookingStatus getStatus();
    }

    interface Summary {
        long getBookings();
        long getCustomers();
        long getGuests();
        long getConfirmed();
        long getCompleted();
        long getCancelled();
        long getRevenue();
        long getProjectedRevenue();
    }
}
