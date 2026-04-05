package com.c4twilight.clinic.repository;

import com.c4twilight.clinic.domain.Appointment;
import com.c4twilight.clinic.domain.AppointmentStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    boolean existsByPatientIdAndSlot_StartTimeAndStatus(
            Long patientId,
            LocalDateTime slotStartTime,
            AppointmentStatus status
    );

    @Lock(PESSIMISTIC_WRITE)
    @Query("""
            select a from Appointment a
            join fetch a.doctor
            join fetch a.patient
            join fetch a.slot
            where a.id = :id and a.status = :status
            """)
    Optional<Appointment> findForUpdateByIdAndStatus(
            @Param("id") Long id,
            @Param("status") AppointmentStatus status
    );

    @Query("""
            select a from Appointment a
            join fetch a.doctor d
            join fetch a.patient p
            join fetch a.slot s
            where a.status = :status
              and (:doctorName is null or lower(d.name) like lower(concat('%', :doctorName, '%')))
              and (:patientName is null or lower(p.name) like lower(concat('%', :patientName, '%')))
            order by s.startTime asc
            """)
    List<Appointment> searchActiveAppointments(
            @Param("doctorName") String doctorName,
            @Param("patientName") String patientName,
            @Param("status") AppointmentStatus status
    );

    @Query("""
            select a from Appointment a
            join fetch a.doctor d
            join fetch a.patient p
            join fetch a.slot s
            where d.id = :doctorId
              and a.status = :status
              and s.startTime >= :dayStart
              and s.startTime < :dayEnd
            order by s.startTime asc
            """)
    List<Appointment> findDoctorDayAppointments(
            @Param("doctorId") Long doctorId,
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd,
            @Param("status") AppointmentStatus status
    );

    @Query("""
            select a from Appointment a
            join fetch a.doctor d
            join fetch a.patient p
            join fetch a.slot s
            where p.id = :patientId
              and a.status = :status
              and s.startTime >= :dayStart
              and s.startTime < :dayEnd
            order by s.startTime asc
            """)
    List<Appointment> findPatientDayAppointments(
            @Param("patientId") Long patientId,
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd,
            @Param("status") AppointmentStatus status
    );
}
