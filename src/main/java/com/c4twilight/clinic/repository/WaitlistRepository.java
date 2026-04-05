package com.c4twilight.clinic.repository;

import com.c4twilight.clinic.domain.WaitlistEntry;
import com.c4twilight.clinic.domain.WaitlistStatus;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;

public interface WaitlistRepository extends JpaRepository<WaitlistEntry, Long> {

    boolean existsByDoctorIdAndPatientIdAndSlotStartTimeAndStatus(
            Long doctorId,
            Long patientId,
            LocalDateTime slotStartTime,
            WaitlistStatus status
    );

    @Query("""
            select coalesce(max(w.position), 0)
            from WaitlistEntry w
            where w.doctor.id = :doctorId
              and w.slotStartTime = :slotStartTime
              and w.status = :status
            """)
    long findMaxPosition(
            @Param("doctorId") Long doctorId,
            @Param("slotStartTime") LocalDateTime slotStartTime,
            @Param("status") WaitlistStatus status
    );

    @Lock(PESSIMISTIC_WRITE)
    @Query("""
            select w from WaitlistEntry w
            join fetch w.patient
            where w.doctor.id = :doctorId
              and w.slotStartTime = :slotStartTime
              and w.status = :status
            order by w.position asc
            """)
    List<WaitlistEntry> findEntriesForUpdate(
            @Param("doctorId") Long doctorId,
            @Param("slotStartTime") LocalDateTime slotStartTime,
            @Param("status") WaitlistStatus status
    );
}
