package com.c4twilight.clinic.repository;

import com.c4twilight.clinic.domain.Doctor;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByNameIgnoreCase(String name);
}
