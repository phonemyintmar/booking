package com.codigo.booking.service;

import com.codigo.booking.database.entity.ClassEntity;
import com.codigo.booking.database.entity.Country;
import com.codigo.booking.database.entity.Pack;
import com.codigo.booking.enums.ClassStatus;
import com.codigo.booking.database.repository.ClassRepository;
import com.codigo.booking.database.repository.CountryRepository;
import com.codigo.booking.database.repository.PackageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Seeds initial data for countries, packages, and class schedules.
 * Only runs if the countries table is empty (first run).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeedingService implements CommandLineRunner {

    private final CountryRepository countryRepository;
    private final PackageRepository aPackageRepository;
    private final ClassRepository classRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (countryRepository.count() > 0) {
            log.info("DataSeeder: Data already exists. Skipping seed.");
            return;
        }

        log.info("DataSeeder: Seeding initial data...");

        // ===== Countries =====
        Country singapore = countryRepository.save(
                Country.builder().name("Singapore").code("SG").build());
        Country myanmar = countryRepository.save(
                Country.builder().name("Myanmar").code("MM").build());
        Country thailand = countryRepository.save(
                Country.builder().name("Thailand").code("TH").build());

        log.info("DataSeeder: Created {} countries", 3);

        // ===== Packages =====
        // Singapore Packages
        aPackageRepository.save(Pack.builder()
                .name("Basic Package SG")
                .country(singapore)
                .credits(5)
                .price(new BigDecimal("49.99"))
                .currency("SGD")
                .validityDays(30)
                .active(true)
                .build());

        aPackageRepository.save(Pack.builder()
                .name("Premium Package SG")
                .country(singapore)
                .credits(15)
                .price(new BigDecimal("129.99"))
                .currency("SGD")
                .validityDays(60)
                .active(true)
                .build());

        aPackageRepository.save(Pack.builder()
                .name("Unlimited Package SG")
                .country(singapore)
                .credits(50)
                .price(new BigDecimal("299.99"))
                .currency("SGD")
                .validityDays(90)
                .active(true)
                .build());

        // Myanmar Packages
        aPackageRepository.save(Pack.builder()
                .name("Basic Package MM")
                .country(myanmar)
                .credits(5)
                .price(new BigDecimal("29.99"))
                .currency("USD")
                .validityDays(30)
                .active(true)
                .build());

        aPackageRepository.save(Pack.builder()
                .name("Premium Package MM")
                .country(myanmar)
                .credits(15)
                .price(new BigDecimal("79.99"))
                .currency("USD")
                .validityDays(60)
                .active(true)
                .build());

        // Thailand Packages
        aPackageRepository.save(Pack.builder()
                .name("Basic Package TH")
                .country(thailand)
                .credits(5)
                .price(new BigDecimal("39.99"))
                .currency("THB")
                .validityDays(30)
                .active(true)
                .build());

        aPackageRepository.save(Pack.builder()
                .name("Premium Package TH")
                .country(thailand)
                .credits(15)
                .price(new BigDecimal("99.99"))
                .currency("THB")
                .validityDays(60)
                .active(true)
                .build());

        log.info("DataSeeder: Created {} packages", 7);

        // ===== Class Schedules =====
        LocalDateTime tomorrow = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0);

        // Singapore Classes
        classRepository.save(ClassEntity.builder()
                .name("1 hr Yoga Class (SG)")
                .description("Beginner-friendly yoga session focusing on flexibility and mindfulness")
                .country(singapore)
                .requiredCredits(1)
                .availableSlots(5)
                .startTime(tomorrow)
                .endTime(tomorrow.plusHours(1))
                .status(ClassStatus.SCHEDULED)
                .build());

        classRepository.save(ClassEntity.builder()
                .name("1.5 hr Pilates Class (SG)")
                .description("Intermediate Pilates class for core strength and posture")
                .country(singapore)
                .requiredCredits(2)
                .availableSlots(8)
                .startTime(tomorrow.plusHours(2))
                .endTime(tomorrow.plusHours(3).plusMinutes(30))
                .status(ClassStatus.SCHEDULED)
                .build());

        classRepository.save(ClassEntity.builder()
                .name("2 hr HIIT Training (SG)")
                .description("High-intensity interval training for advanced fitness enthusiasts")
                .country(singapore)
                .requiredCredits(3)
                .availableSlots(10)
                .startTime(tomorrow.plusHours(5))
                .endTime(tomorrow.plusHours(7))
                .status(ClassStatus.SCHEDULED)
                .build());

        // Myanmar Classes
        classRepository.save(ClassEntity.builder()
                .name("1 hr Meditation Class (MM)")
                .description("Guided meditation for stress relief and mental clarity")
                .country(myanmar)
                .requiredCredits(1)
                .availableSlots(15)
                .startTime(tomorrow)
                .endTime(tomorrow.plusHours(1))
                .status(ClassStatus.SCHEDULED)
                .build());

        classRepository.save(ClassEntity.builder()
                .name("1.5 hr Yoga Class (MM)")
                .description("Traditional yoga practice with experienced instructor")
                .country(myanmar)
                .requiredCredits(2)
                .availableSlots(10)
                .startTime(tomorrow.plusHours(3))
                .endTime(tomorrow.plusHours(4).plusMinutes(30))
                .status(ClassStatus.SCHEDULED)
                .build());

        // Thailand Classes
        classRepository.save(ClassEntity.builder()
                .name("1 hr Muay Thai Class (TH)")
                .description("Introduction to Muay Thai kickboxing techniques")
                .country(thailand)
                .requiredCredits(2)
                .availableSlots(6)
                .startTime(tomorrow.plusHours(1))
                .endTime(tomorrow.plusHours(2))
                .status(ClassStatus.SCHEDULED)
                .build());

        classRepository.save(ClassEntity.builder()
                .name("1 hr Yoga by the Beach (TH)")
                .description("Relaxing beachside yoga session for all levels")
                .country(thailand)
                .requiredCredits(1)
                .availableSlots(20)
                .startTime(tomorrow.plusHours(4))
                .endTime(tomorrow.plusHours(5))
                .status(ClassStatus.SCHEDULED)
                .build());

        // Additional classes for the day after tomorrow
        LocalDateTime dayAfterTomorrow = tomorrow.plusDays(1);

        classRepository.save(ClassEntity.builder()
                .name("2 hr Dance Fitness (SG)")
                .description("Fun and energetic dance workout for all fitness levels")
                .country(singapore)
                .requiredCredits(2)
                .availableSlots(12)
                .startTime(dayAfterTomorrow)
                .endTime(dayAfterTomorrow.plusHours(2))
                .status(ClassStatus.SCHEDULED)
                .build());

        classRepository.save(ClassEntity.builder()
                .name("1 hr Strength Training (MM)")
                .description("Full body strength training with weights")
                .country(myanmar)
                .requiredCredits(1)
                .availableSlots(8)
                .startTime(dayAfterTomorrow.plusHours(2))
                .endTime(dayAfterTomorrow.plusHours(3))
                .status(ClassStatus.SCHEDULED)
                .build());

        log.info("DataSeeder: Created {} class schedules", 9);
        log.info("DataSeeder: Initial data seeding completed successfully!");
    }
}
