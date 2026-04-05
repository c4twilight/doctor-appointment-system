package com.c4twilight.clinic.repository;

import com.c4twilight.clinic.domain.Patient;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByNameIgnoreCase(String name);

    @Lock(PESSIMISTIC_WRITE)
    @Query("select p from Patient p where p.id = :id")
    Optional<Patient> findByIdForUpdate(@Param("id") Long id);
}
