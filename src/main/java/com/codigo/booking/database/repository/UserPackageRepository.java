package com.codigo.booking.database.repository;

import com.codigo.booking.database.entity.UserPackage;
import com.codigo.booking.enums.PackageStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UserPackageRepository extends JpaRepository<UserPackage, Long> {

    List<UserPackage> findByUserId(Long userId);

    Page<UserPackage> findByUserId(Long userId, Pageable pageable);

    @Query("SELECT up FROM UserPackage up " +
           "WHERE up.user.id = :userId " +
           "AND up.creditPack.country.id = :countryId " +
           "AND up.status = :status " +
           "AND up.expiresAt > :now " +
           "AND up.remainingCredits >= :requiredCredits " +
           "ORDER BY up.expiresAt ASC")
    List<UserPackage> findEligiblePackages(
            @Param("userId") Long userId,
            @Param("countryId") Long countryId,
            @Param("status") PackageStatus status,
            @Param("now") LocalDateTime now,
            @Param("requiredCredits") Integer requiredCredits);

    @Query("SELECT up FROM UserPackage up " +
           "WHERE up.status = 'ACTIVE' " +
           "AND up.expiresAt < :now")
    List<UserPackage> findExpiredActivePackages(@Param("now") LocalDateTime now);
}
