package com.codigo.booking.business.booking;

import com.codigo.booking.business.user.IUserBusiness;
import com.codigo.booking.dto.response.BookingResponse;
import com.codigo.booking.database.entity.Booking;
import com.codigo.booking.database.entity.ClassEntity;
import com.codigo.booking.database.entity.User;
import com.codigo.booking.database.entity.UserPackage;
import com.codigo.booking.enums.BookingStatus;
import com.codigo.booking.enums.ClassStatus;
import com.codigo.booking.enums.PackageStatus;
import com.codigo.booking.enums.TransactionType;
import com.codigo.booking.exception.*;
import com.codigo.booking.database.repository.BookingRepository;
import com.codigo.booking.database.repository.ClassRepository;
import com.codigo.booking.database.repository.UserPackageRepository;
import com.codigo.booking.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingBusinessImpl implements IBookingBusiness {

    private final BookingRepository bookingRepository;
    private final ClassRepository classRepository;
    private final UserPackageRepository userPackageRepository;
    private final IUserBusiness userBusiness;
    private final RedissonClient redissonClient;
    private final TransactionService transactionService;

    private static final String LOCK_PREFIX = "lock:class:booking:";
    private static final long LOCK_WAIT_TIME = 10; // seconds to wait to acquire lock
    private static final long LOCK_LEASE_TIME = 30; // seconds to hold lock max
    private static final long CANCEL_REFUND_HOURS = 4; // hours before class start for refund eligibility

    @Transactional
    public BookingResponse bookClass(Long classScheduleId) {
        User user = userBusiness.getCurrentUser();
        String lockKey = LOCK_PREFIX + classScheduleId;
        RLock lock = redissonClient.getLock(lockKey);

        try {
            boolean acquired = lock.tryLock(LOCK_WAIT_TIME, LOCK_LEASE_TIME, TimeUnit.SECONDS);
            if (!acquired) {
                throw new ConflictException(
                        "Unable to process booking at this time. The class is being booked by other users. Please try again.");
            }

            log.debug("Lock acquired for class {} by user {}", classScheduleId, user.getEmail());

            ClassEntity classEntity = validateClassForBooking(classScheduleId, user);

            // Find eligible user package
            List<UserPackage> eligiblePackages = findEligiblePackages(user, classEntity);
            UserPackage selectedPackage = eligiblePackages.get(0);

            // Check if class is full — return error (user ka wait list chin tl so yin
            // decide loh ya)
            long currentBooked = bookingRepository.countByClassEntityIdAndStatus(
                    classScheduleId, BookingStatus.BOOKED);

            if (currentBooked >= classEntity.getAvailableSlots()) {
                throw new BookingFullException("Booking full. No available slots for this class. " +
                        "You can choose to join the waitlist.");
            }

            log.info("Slot available for class {}. Booking user {} (slot {}/{})",
                    classScheduleId, user.getEmail(),
                    currentBooked + 1, classEntity.getAvailableSlots());

            // Deduct credits from package
            selectedPackage.setRemainingCredits(
                    selectedPackage.getRemainingCredits() - classEntity.getRequiredCredits());
            userPackageRepository.save(selectedPackage);

            // Create booking
            Booking booking = Booking.builder()
                    .user(user)
                    .classEntity(classEntity)
                    .userPackage(selectedPackage)
                    .creditsUsed(classEntity.getRequiredCredits())
                    .status(BookingStatus.BOOKED)
                    .checkedIn(false)
                    .bookedAt(LocalDateTime.now())
                    .build();

            booking = bookingRepository.save(booking);

            log.info("Booking created: user={}, class={}, status=BOOKED, credits={}",
                    user.getEmail(), classEntity.getName(), classEntity.getRequiredCredits());

            // Record transaction
            transactionService.recordTransaction(
                    user,
                    TransactionType.BOOKING,
                    "Booked class: " + classEntity.getName(),
                    -classEntity.getRequiredCredits(),
                    null,
                    booking.getId(),
                    selectedPackage.getId());

            return mapToBookingResponse(booking);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConflictException("Booking was interrupted. Please try again.");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
                log.debug("Lock released for class {}", classScheduleId);
            }
        }
    }

    @Transactional
    public BookingResponse waitlistClass(Long classScheduleId) {
        User user = userBusiness.getCurrentUser();
        String lockKey = LOCK_PREFIX + classScheduleId;
        RLock lock = redissonClient.getLock(lockKey);

        try {
            boolean acquired = lock.tryLock(LOCK_WAIT_TIME, LOCK_LEASE_TIME, TimeUnit.SECONDS);
            if (!acquired) {
                throw new ConflictException(
                        "Unable to process waitlist at this time. Please try again.");
            }

            log.debug("Lock acquired for waitlist class {} by user {}", classScheduleId, user.getEmail());

            ClassEntity classEntity = validateClassForBooking(classScheduleId, user);

            // Find eligible user package
            List<UserPackage> eligiblePackages = findEligiblePackages(user, classEntity);
            UserPackage selectedPackage = eligiblePackages.get(0); // to get the package nerest to exp date

            // Verify class is actually full
            long currentBooked = bookingRepository.countByClassEntityIdAndStatus(
                    classScheduleId, BookingStatus.BOOKED);

            if (currentBooked < classEntity.getAvailableSlots()) {
                throw new BadRequestException(
                        "Class still has available slots. Please use the booking endpoint instead.");
            }

            log.info("Class {} is full ({}/{}). Adding user {} to waitlist",
                    classScheduleId, currentBooked,
                    classEntity.getAvailableSlots(), user.getEmail());

            // Deduct credits from package
            selectedPackage.setRemainingCredits(
                    selectedPackage.getRemainingCredits() - classEntity.getRequiredCredits());
            userPackageRepository.save(selectedPackage);

            // Create waitlisted booking
            Booking booking = Booking.builder()
                    .user(user)
                    .classEntity(classEntity)
                    .userPackage(selectedPackage)
                    .creditsUsed(classEntity.getRequiredCredits())
                    .status(BookingStatus.WAITLISTED)
                    .checkedIn(false)
                    .bookedAt(LocalDateTime.now())
                    .build();

            booking = bookingRepository.save(booking);

            log.info("Waitlist created: user={}, class={}, status=WAITLISTED, credits={}",
                    user.getEmail(), classEntity.getName(), classEntity.getRequiredCredits());

            // Record transaction
            transactionService.recordTransaction(
                    user,
                    TransactionType.WAITLISTED,
                    "Waitlisted for class: " + classEntity.getName(), -classEntity.getRequiredCredits(),
                    null,
                    booking.getId(),
                    selectedPackage.getId());

            return mapToBookingResponse(booking);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConflictException("Waitlist was interrupted. Please try again.");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
                log.debug("Lock released for class {}", classScheduleId);
            }
        }
    }

    private ClassEntity validateClassForBooking(Long classScheduleId, User user) {
        ClassEntity classEntity = classRepository.findById(classScheduleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Class", "id", classScheduleId));

        if (classEntity.getStatus() != ClassStatus.SCHEDULED) {
            throw new BadRequestException("This class is not available for booking. Status: "
                    + classEntity.getStatus());
        }

        if (classEntity.getStartTime().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Cannot book a class that has already started");
        }

        boolean alreadyBooked = bookingRepository.existsByUserIdAndClassEntityIdAndStatusIn(
                user.getId(), classScheduleId,
                Arrays.asList(BookingStatus.BOOKED, BookingStatus.WAITLISTED));
        if (alreadyBooked) {
            throw new ConflictException("You already have an active booking for this class");
        }

        boolean hasOverlap = bookingRepository.hasOverlappingBooking(
                user.getId(),
                classEntity.getStartTime(),
                classEntity.getEndTime());
        if (hasOverlap) {
            throw new ConflictException(
                    "You have another booking that overlaps with this class time");
        }

        return classEntity;
    }

    private List<UserPackage> findEligiblePackages(User user, ClassEntity classEntity) {
        List<UserPackage> eligiblePackages = userPackageRepository.findEligiblePackages(
                user.getId(),
                classEntity.getCountry().getId(),
                PackageStatus.ACTIVE,
                LocalDateTime.now(),
                classEntity.getRequiredCredits());

        if (eligiblePackages.isEmpty()) {
            throw new InsufficientCreditsException(
                    "No eligible package found for " + classEntity.getCountry().getName() +
                            " with at least " + classEntity.getRequiredCredits() + " credits. " +
                            "Please purchase a package for this country.");
        }

        return eligiblePackages;
    }

    // - If BOOKED and cancelled >= 4hrs before class start → refund credits
    // - If BOOKED and cancelled < 4hrs before class start → no refund
    // - If WAITLISTED → always refund credits
    // - If was BOOKED → promote first WAITLISTED user (FIFO)
    @Transactional
    // @CacheEvict(value = {"classSchedules", "classSchedulesByCountry"}, allEntries
    // = true)
    public BookingResponse cancelBooking(Long bookingId) {
        User user = userBusiness.getCurrentUser();
        String lockKey = null;
        RLock lock = null;

        Booking booking = bookingRepository.findByIdAndUserId(bookingId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        if (booking.getStatus() != BookingStatus.BOOKED &&
                booking.getStatus() != BookingStatus.WAITLISTED) {
            throw new BadRequestException(
                    "Only BOOKED or WAITLISTED bookings can be cancelled. Current status: "
                            + booking.getStatus());
        }

        ClassEntity classEntity = booking.getClassEntity();
        lockKey = LOCK_PREFIX + classEntity.getId();
        lock = redissonClient.getLock(lockKey);

        try {
            boolean acquired = lock.tryLock(LOCK_WAIT_TIME, LOCK_LEASE_TIME, TimeUnit.SECONDS);
            if (!acquired) {
                throw new ConflictException("Unable to process cancellation at this time. Please try again.");
            }

            BookingStatus previousStatus = booking.getStatus();
            boolean shouldRefund = false;

            if (previousStatus == BookingStatus.WAITLISTED) {
                shouldRefund = true;
                log.info("Cancelling waitlisted booking {} for user {}", bookingId, user.getEmail());
            } else if (previousStatus == BookingStatus.BOOKED) {
                LocalDateTime refundDeadline = classEntity.getStartTime().minusHours(CANCEL_REFUND_HOURS);
                if (LocalDateTime.now().isBefore(refundDeadline)) {
                    shouldRefund = true;
                    log.info("Cancelling booked booking {} with refund (>= {}hrs before class)",
                            bookingId, CANCEL_REFUND_HOURS);
                } else {
                    log.info("Cancelling booked booking {} WITHOUT refund (< {}hrs before class)",
                            bookingId, CANCEL_REFUND_HOURS);
                }
            }

            if (shouldRefund) {
                UserPackage userPackage = booking.getUserPackage();
                userPackage.setRemainingCredits(
                        userPackage.getRemainingCredits() + booking.getCreditsUsed());
                userPackageRepository.save(userPackage);
                // refund tae time mhr expire nay yin yaw? :3 nout mha pop
                log.info("Refunded {} credits to user {} package {}",
                        booking.getCreditsUsed(), user.getEmail(), userPackage.getId());
            }

            booking.setStatus(BookingStatus.CANCELLED);
            booking.setCancelledAt(LocalDateTime.now());
            bookingRepository.save(booking);

            // Record transaction
            if (shouldRefund) {
                String description = previousStatus == BookingStatus.WAITLISTED
                        ? "Refund from waitlist cancellation for class: " + classEntity.getName()
                        : "Booking cancelled with refund for class: " + classEntity.getName();
                transactionService.recordTransaction(
                        user,
                        previousStatus == BookingStatus.WAITLISTED ? TransactionType.REFUND_FROM_WAITLIST
                                : TransactionType.CREDITS_REFUNDED,
                        description,
                        booking.getCreditsUsed(),
                        null,
                        booking.getId(),
                        booking.getUserPackage().getId());
            } else {
                transactionService.recordTransaction(
                        user,
                        TransactionType.BOOKING_CANCELLED,
                        "Booking cancelled (no refund) for class: " + classEntity.getName(),
                        null,
                        null,
                        booking.getId(),
                        booking.getUserPackage().getId());
            }

            if (previousStatus == BookingStatus.BOOKED) {
                promoteWaitlistUser(classEntity.getId());
            }

            return mapToBookingResponse(booking);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConflictException("Cancellation was interrupted. Please try again.");
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private void promoteWaitlistUser(Long classScheduleId) {
        Optional<Booking> firstWaitlisted = bookingRepository
                .findFirstByClassEntityIdAndStatusOrderByBookedAtAsc(
                        classScheduleId, BookingStatus.WAITLISTED);

        firstWaitlisted.ifPresent(waitlistedBooking -> {
            waitlistedBooking.setStatus(BookingStatus.BOOKED);
            bookingRepository.save(waitlistedBooking);
            log.info("Promoted waitlisted user {} to BOOKED for class {}",
                    waitlistedBooking.getUser().getEmail(), classScheduleId);
        });
    }

    @Transactional
    public BookingResponse checkIn(Long bookingId) {
        User user = userBusiness.getCurrentUser();

        Booking booking = bookingRepository.findByIdAndUserId(bookingId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        if (booking.getStatus() != BookingStatus.BOOKED) {
            throw new BadRequestException("Only BOOKED bookings can be checked in. Current status: "
                    + booking.getStatus());
        }

        if (booking.getCheckedIn()) {
            throw new BadRequestException("You have already checked in to this class");
        }

        ClassEntity classEntity = booking.getClassEntity();
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime checkInWindowStart = classEntity.getStartTime();
        if (now.isBefore(checkInWindowStart)) {
            throw new BadRequestException("Check-in is not available yet. Class start at: "
                    + classEntity.getStartTime());
        }

        if (now.isAfter(classEntity.getEndTime())) {
            throw new BadRequestException("Check-in window has ended. The class has already finished.");
        }

        booking.setCheckedIn(true);
        booking = bookingRepository.save(booking);

        log.info("User {} checked in to class {}", user.getEmail(), classEntity.getName());

        return mapToBookingResponse(booking);
    }

    public List<BookingResponse> getUserBookings(Long userId) {
        return bookingRepository.findByUserId(userId).stream()
                .map(this::mapToBookingResponse)
                .collect(Collectors.toList());
    }

    public List<BookingResponse> getUserBookingsByStatus(Long userId, BookingStatus status) {
        return bookingRepository.findByUserIdAndStatus(userId, status).stream()
                .map(this::mapToBookingResponse)
                .collect(Collectors.toList());
    }

    private BookingResponse mapToBookingResponse(Booking booking) {
        ClassEntity cs = booking.getClassEntity();
        return BookingResponse.builder()
                .id(booking.getId())
                .classScheduleId(cs.getId())
                .className(cs.getName())
                .countryName(cs.getCountry().getName())
                .countryCode(cs.getCountry().getCode())
                .creditsUsed(booking.getCreditsUsed())
                .status(booking.getStatus().name())
                .checkedIn(booking.getCheckedIn())
                .classStartTime(cs.getStartTime())
                .classEndTime(cs.getEndTime())
                .bookedAt(booking.getBookedAt())
                .cancelledAt(booking.getCancelledAt())
                .build();
    }
}
