package com.learningplatform.repository;

import com.learningplatform.entity.Booking;
import com.learningplatform.entity.Offering;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    // Fetch all bookings for a parent with sessions eagerly (for display)
    @Query("SELECT DISTINCT b FROM Booking b JOIN FETCH b.offering o JOIN FETCH o.sessions WHERE b.parent.id = :parentId")
    List<Booking> findByParentId(Long parentId);

    // Check if the parent already has a booking for this offering (used for duplicate guard)
    boolean existsByParentIdAndOfferingId(Long parentId, Long offeringId);

    // Pessimistic lock: lock all existing bookings for this parent to prevent concurrent overlap
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b JOIN b.offering o JOIN o.sessions s WHERE b.parent.id = :parentId")
    List<Booking> findByParentIdWithLock(Long parentId);

    // Detect session time overlap for a parent across already-booked offerings
    @Query("""
            SELECT COUNT(s) FROM Session s
            JOIN s.offering o
            JOIN Booking b ON b.offering = o
            WHERE b.parent.id = :parentId
              AND s.startTime < :endTime
              AND s.endTime > :startTime
            """)
    long countOverlappingSessions(Long parentId, Instant startTime, Instant endTime);
}
