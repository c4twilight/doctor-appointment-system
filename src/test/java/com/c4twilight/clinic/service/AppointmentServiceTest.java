package com.c4twilight.clinic.service;

import com.c4twilight.clinic.domain.Doctor;
import com.c4twilight.clinic.domain.Patient;
import com.c4twilight.clinic.repository.AppointmentRepository;
import com.c4twilight.clinic.repository.DoctorAvailabilitySlotRepository;
import com.c4twilight.clinic.repository.DoctorRepository;
import com.c4twilight.clinic.repository.PatientRepository;
import com.c4twilight.clinic.repository.WaitlistRepository;
import com.c4twilight.clinic.service.dto.BookingOutcome;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class AppointmentServiceTest {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private DoctorAvailabilitySlotRepository slotRepository;

    @Autowired
    private WaitlistRepository waitlistRepository;

    @BeforeEach
    void setup() {
        appointmentRepository.deleteAll();
        waitlistRepository.deleteAll();
        slotRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
    }

    @Test
    void shouldBookAndCancelSlot() {
        Doctor doctor = appointmentService.registerDoctor("Curious", "Cardiologist");
        Patient patient = appointmentService.registerPatient("PatientA");
        LocalDate date = LocalDate.of(2026, 4, 5);

        appointmentService.declareAvailability(doctor.getId(), date, List.of(12));
        BookingOutcome booked = appointmentService.bookAppointment(patient.getId(), doctor.getId(), date, 12, false);
        assertEquals("BOOKED", booked.result());
        assertEquals(0, appointmentService.showAvailability(date).size());

        appointmentService.cancelAppointment(booked.bookingId());
        assertEquals(1, appointmentService.showAvailability(date).size());
    }

    @Test
    void shouldPromoteFromWaitlistOnCancel() {
        Doctor doctor = appointmentService.registerDoctor("Dreadful", "Orthopedic");
        Patient patientA = appointmentService.registerPatient("PatientA");
        Patient patientB = appointmentService.registerPatient("PatientB");
        LocalDate date = LocalDate.of(2026, 4, 5);

        appointmentService.declareAvailability(doctor.getId(), date, List.of(11));
        BookingOutcome bookingA = appointmentService.bookAppointment(patientA.getId(), doctor.getId(), date, 11, false);
        BookingOutcome waitlisted = appointmentService.bookAppointment(patientB.getId(), doctor.getId(), date, 11, true);

        assertEquals("WAITLISTED", waitlisted.result());

        appointmentService.cancelAppointment(bookingA.bookingId());
        assertEquals(1, appointmentService.getPatientAppointmentsForDay(patientB.getId(), date).size());
    }

    @Test
    void shouldPreventDoubleBookingForSamePatientSameHour() {
        Doctor doctor1 = appointmentService.registerDoctor("Doc1", "Cardiology");
        Doctor doctor2 = appointmentService.registerDoctor("Doc2", "Dermatology");
        Patient patient = appointmentService.registerPatient("PatientA");
        LocalDate date = LocalDate.of(2026, 4, 5);

        appointmentService.declareAvailability(doctor1.getId(), date, List.of(10));
        appointmentService.declareAvailability(doctor2.getId(), date, List.of(10));

        appointmentService.bookAppointment(patient.getId(), doctor1.getId(), date, 10, false);
        assertThrows(
                IllegalStateException.class,
                () -> appointmentService.bookAppointment(patient.getId(), doctor2.getId(), date, 10, false)
        );
    }
}
