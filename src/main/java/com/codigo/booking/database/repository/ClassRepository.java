package com.codigo.booking.database.repository;

import com.codigo.booking.database.entity.ClassEntity;
import com.codigo.booking.enums.ClassStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ClassRepository extends JpaRepository<ClassEntity, Long> {



    @Query("SELECT cs FROM ClassEntity cs " +
           "WHERE cs.status = :status " +
           "AND cs.startTime > :now " +
           "ORDER BY cs.startTime ASC")
    List<ClassEntity> findUpcomingClasses(
            @Param("status") ClassStatus status,
            @Param("now") LocalDateTime now);

    @Query("SELECT cs FROM ClassEntity cs " +
           "WHERE cs.status = :status " +
           "AND cs.startTime > :now")
    Page<ClassEntity> findUpcomingClasses(
            @Param("status") ClassStatus status,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    @Query("SELECT cs FROM ClassEntity cs " +
           "WHERE cs.country.id = :countryId " +
           "AND cs.status = :status " +
           "AND cs.startTime > :now " +
           "ORDER BY cs.startTime ASC")
    List<ClassEntity> findUpcomingClassesByCountry(
            @Param("countryId") Long countryId,
            @Param("status") ClassStatus status,
            @Param("now") LocalDateTime now);

    @Query("SELECT cs FROM ClassEntity cs " +
           "WHERE cs.country.id = :countryId " +
           "AND cs.status = :status " +
           "AND cs.startTime > :now")
    Page<ClassEntity> findUpcomingClassesByCountry(
            @Param("countryId") Long countryId,
            @Param("status") ClassStatus status,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    @Query("SELECT cs FROM ClassEntity cs " +
           "WHERE cs.status IN :statuses " +
           "AND cs.endTime < :now")
    List<ClassEntity> findEndedClasses(
            @Param("statuses") List<ClassStatus> statuses,
            @Param("now") LocalDateTime now);
}
