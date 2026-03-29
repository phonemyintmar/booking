package com.codigo.booking.scheduler;

import com.codigo.booking.database.entity.Booking;
import com.codigo.booking.database.entity.ClassEntity;
import com.codigo.booking.database.entity.UserPackage;
import com.codigo.booking.enums.BookingStatus;
import com.codigo.booking.enums.ClassStatus;
import com.codigo.booking.database.repository.BookingRepository;
import com.codigo.booking.database.repository.ClassRepository;
import com.codigo.booking.database.repository.UserPackageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Quartz Job: Runs every minute.
 *
 * 1. Finds classes that have ended (end_time < now, status SCHEDULED or ONGOING)
 * 2. Marks them as COMPLETED
 * 3. Refunds credits to all WAITLISTED users for those classes
 * 4. Marks BOOKED bookings as COMPLETED
 * 5. Marks WAITLISTED bookings as CANCELLED (with refund)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClassEndJob implements Job {

    private final ClassRepository classRepository;
    private final BookingRepository bookingRepository;
    private final UserPackageRepository userPackageRepository;

    @Override
    @Transactional
    public void execute(JobExecutionContext context) throws JobExecutionException {
        log.debug("ClassEndJob: Checking for ended classes...");

        LocalDateTime now = LocalDateTime.now();

        // Find classes that have ended but haven't been marked as COMPLETED
        List<ClassEntity> endedClasses = classRepository.findEndedClasses(
                Arrays.asList(ClassStatus.SCHEDULED, ClassStatus.ONGOING), now);

        if (endedClasses.isEmpty()) {
            return;
        }

        log.info("ClassEndJob: Found {} classes that have ended", endedClasses.size());

        for (ClassEntity classEntity : endedClasses) {
            try {
                processEndedClass(classEntity);
            } catch (Exception e) {
                log.error("ClassEndJob: Error processing class {}: {}",
                        classEntity.getId(), e.getMessage(), e);
            }
        }
    }

    private void processEndedClass(ClassEntity classEntity) {
        log.info("ClassEndJob: Processing ended class: {} (ID: {})",
                classEntity.getName(), classEntity.getId());

        // Mark class as COMPLETED
        classEntity.setStatus(ClassStatus.COMPLETED);
        classRepository.save(classEntity);

        // Handle BOOKED bookings → mark as COMPLETED
        List<Booking> bookedBookings = bookingRepository.findByClassEntityIdAndStatus(
                classEntity.getId(), BookingStatus.BOOKED);
        for (Booking booking : bookedBookings) {
            booking.setStatus(BookingStatus.COMPLETED);
            bookingRepository.save(booking);
            log.debug("ClassEndJob: Marked booking {} as COMPLETED for user {}",
                    booking.getId(), booking.getUser().getEmail());
        }

        // Handle WAITLISTED bookings → refund credits and mark as CANCELLED
        List<Booking> waitlistedBookings = bookingRepository
                .findByClassEntityIdAndStatusOrderByBookedAtAsc(
                        classEntity.getId(), BookingStatus.WAITLISTED);

        for (Booking booking : waitlistedBookings) {
            // Refund credits back to user's package
            UserPackage userPackage = booking.getUserPackage();
            userPackage.setRemainingCredits(
                    userPackage.getRemainingCredits() + booking.getCreditsUsed());
            userPackageRepository.save(userPackage);

            // Mark booking as CANCELLED
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setCancelledAt(LocalDateTime.now());
            bookingRepository.save(booking);

            log.info("ClassEndJob: Refunded {} credits to user {} and cancelled waitlisted booking {}",
                    booking.getCreditsUsed(), booking.getUser().getEmail(), booking.getId());
        }

        log.info("ClassEndJob: Completed processing class {}. " +
                        "Completed: {} bookings, Refunded & cancelled: {} waitlisted",
                classEntity.getId(), bookedBookings.size(), waitlistedBookings.size());
    }
}
