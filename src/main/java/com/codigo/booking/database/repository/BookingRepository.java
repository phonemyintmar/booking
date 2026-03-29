package com.codigo.booking.database.repository;

import com.codigo.booking.database.entity.Booking;
import com.codigo.booking.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);

    List<Booking> findByUserIdAndStatus(Long userId, BookingStatus status);

    Optional<Booking> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndClassEntityIdAndStatusIn(
            Long userId, Long classEntityId, List<BookingStatus> statuses);

    long countByClassEntityIdAndStatus(Long classEntityId, BookingStatus status);

    List<Booking> findByClassEntityIdAndStatus(Long classEntityId, BookingStatus status);


    Optional<Booking> findFirstByClassEntityIdAndStatusOrderByBookedAtAsc(
            Long classEntityId, BookingStatus status);


    @Query("SELECT COUNT(b) > 0 FROM Booking b " +
           "JOIN b.classEntity cs " +
           "WHERE b.user.id = :userId " +
           "AND b.status = 'BOOKED' " +
           "AND cs.startTime < :endTime " +
           "AND cs.endTime > :startTime")
    boolean hasOverlappingBooking(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);


    List<Booking> findByClassEntityIdAndStatusOrderByBookedAtAsc(
            Long classEntityId, BookingStatus status);
}
