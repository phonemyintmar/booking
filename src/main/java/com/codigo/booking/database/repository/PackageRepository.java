package com.codigo.booking.database.repository;

import com.codigo.booking.database.entity.Pack;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PackageRepository extends JpaRepository<Pack, Long> {

    List<Pack> findByCountryIdAndActiveTrue(Long countryId);

    Page<Pack> findByCountryIdAndActiveTrue(Long countryId, Pageable pageable);

    List<Pack> findAllByActiveTrue();
}
