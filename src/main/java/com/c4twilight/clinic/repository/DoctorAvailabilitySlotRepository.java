package com.c4twilight.clinic.repository;

import com.c4twilight.clinic.domain.DoctorAvailabilitySlot;
import com.c4twilight.clinic.domain.SlotStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;

public interface DoctorAvailabilitySlotRepository extends JpaRepository<DoctorAvailabilitySlot, Long> {

    boolean existsByDoctorIdAndStartTime(Long doctorId, LocalDateTime startTime);

    @Lock(PESSIMISTIC_WRITE)
    @Query("""
            select s from DoctorAvailabilitySlot s
            join fetch s.doctor d
            where d.id = :doctorId and s.startTime = :startTime
            """)
    Optional<DoctorAvailabilitySlot> findForUpdateByDoctorAndStartTime(
            @Param("doctorId") Long doctorId,
            @Param("startTime") LocalDateTime startTime
    );

    @Query("""
            select s from DoctorAvailabilitySlot s
            join fetch s.doctor d
            where s.startTime >= :dayStart and s.startTime < :dayEnd and s.status = :status
            order by s.startTime asc, d.name asc
            """)
    List<DoctorAvailabilitySlot> findDaySlotsByStatus(
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd,
            @Param("status") SlotStatus status
    );
}
