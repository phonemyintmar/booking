package com.codigo.booking.business.classes;

import com.codigo.booking.dto.response.ClassResponse;
import com.codigo.booking.database.entity.ClassEntity;
import com.codigo.booking.enums.BookingStatus;
import com.codigo.booking.enums.ClassStatus;
import com.codigo.booking.exception.ResourceNotFoundException;
import com.codigo.booking.database.repository.BookingRepository;
import com.codigo.booking.database.repository.ClassRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClassBusinessImpl implements IClassBusiness {

    private final ClassRepository classRepository;
    private final BookingRepository bookingRepository;

    public List<ClassResponse> getAllUpcomingClasses() {
        return classRepository
                .findUpcomingClasses(ClassStatus.SCHEDULED, LocalDateTime.now())
                .stream()
                .map(this::mapToClassScheduleResponse).toList();
    }

    public List<ClassResponse> getClassesByCountry(Long countryId) {
        return classRepository
                .findUpcomingClassesByCountry(countryId, ClassStatus.SCHEDULED, LocalDateTime.now())
                .stream()
                .map(this::mapToClassScheduleResponse)
                .collect(Collectors.toList());
    }

    public ClassResponse getClassById(Long classId) {
        ClassEntity cs = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Class schedule", "id", classId));
        return mapToClassScheduleResponse(cs);
    }

    private ClassResponse mapToClassScheduleResponse(ClassEntity cs) {
        long bookedCount = bookingRepository.countByClassEntityIdAndStatus(
                cs.getId(), BookingStatus.BOOKED);
        long waitlistCount = bookingRepository.countByClassEntityIdAndStatus(
                cs.getId(), BookingStatus.WAITLISTED);
        int remainingSlots = Math.max(0, cs.getAvailableSlots() - (int) bookedCount);

        return ClassResponse.builder()
                .id(cs.getId())
                .name(cs.getName())
                .description(cs.getDescription())
                .countryId(cs.getCountry().getId())
                .countryName(cs.getCountry().getName())
                .countryCode(cs.getCountry().getCode())
                .requiredCredits(cs.getRequiredCredits())
                .availableSlots(cs.getAvailableSlots())
                .bookedCount((int) bookedCount)
                .waitlistCount((int) waitlistCount)
                .remainingSlots(remainingSlots)
                .startTime(cs.getStartTime())
                .endTime(cs.getEndTime())
                .status(cs.getStatus().name())
                .build();
    }
}
