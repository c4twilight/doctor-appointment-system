package com.c4twilight.clinic.service;

import com.c4twilight.clinic.domain.Doctor;
import com.c4twilight.clinic.domain.Patient;
import com.c4twilight.clinic.repository.AppointmentRepository;
import com.c4twilight.clinic.repository.DoctorAvailabilitySlotRepository;
import com.c4twilight.clinic.repository.DoctorRepository;
import com.c4twilight.clinic.repository.PatientRepository;
import com.c4twilight.clinic.repository.WaitlistRepository;
import com.c4twilight.clinic.service.dto.AppointmentView;
import com.c4twilight.clinic.service.dto.BookingOutcome;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    @Test
    void shouldRejectInvalidSlotHourDuringAvailabilityDeclaration() {
        Doctor doctor = appointmentService.registerDoctor("Curious", "Cardiology");
        LocalDate date = LocalDate.of(2026, 4, 6);

        assertThrows(
                IllegalArgumentException.class,
                () -> appointmentService.declareAvailability(doctor.getId(), date, List.of(8))
        );
    }

    @Test
    void shouldSkipDuplicateAvailabilitySlots() {
        Doctor doctor = appointmentService.registerDoctor("DupDoc", "Cardiology");
        LocalDate date = LocalDate.of(2026, 4, 6);

        int firstCreate = appointmentService.declareAvailability(doctor.getId(), date, List.of(9, 10));
        int secondCreate = appointmentService.declareAvailability(doctor.getId(), date, List.of(10));

        assertEquals(2, firstCreate);
        assertEquals(0, secondCreate);
        assertEquals(2, appointmentService.showAvailability(date).size());
    }

    @Test
    void shouldRejectBookingFilledSlotWhenWaitlistDisabled() {
        Doctor doctor = appointmentService.registerDoctor("BusyDoc", "Cardiology");
        Patient patientA = appointmentService.registerPatient("PatientA");
        Patient patientB = appointmentService.registerPatient("PatientB");
        LocalDate date = LocalDate.of(2026, 4, 6);

        appointmentService.declareAvailability(doctor.getId(), date, List.of(12));
        appointmentService.bookAppointment(patientA.getId(), doctor.getId(), date, 12, false);

        assertThrows(
                IllegalStateException.class,
                () -> appointmentService.bookAppointment(patientB.getId(), doctor.getId(), date, 12, false)
        );
    }

    @Test
    void shouldSkipConflictingWaitlistedPatientAndPromoteNextCandidate() {
        Doctor doctorA = appointmentService.registerDoctor("DoctorA", "Cardiology");
        Doctor doctorB = appointmentService.registerDoctor("DoctorB", "Dermatology");
        Patient bookedPatient = appointmentService.registerPatient("BookedPatient");
        Patient waitlistedConflicting = appointmentService.registerPatient("WaitlistedOne");
        Patient waitlistedNext = appointmentService.registerPatient("WaitlistedTwo");
        LocalDate date = LocalDate.of(2026, 4, 6);

        appointmentService.declareAvailability(doctorA.getId(), date, List.of(11));
        appointmentService.declareAvailability(doctorB.getId(), date, List.of(11));

        BookingOutcome original = appointmentService.bookAppointment(bookedPatient.getId(), doctorA.getId(), date, 11, false);
        appointmentService.bookAppointment(waitlistedConflicting.getId(), doctorA.getId(), date, 11, true);
        appointmentService.bookAppointment(waitlistedNext.getId(), doctorA.getId(), date, 11, true);
        appointmentService.bookAppointment(waitlistedConflicting.getId(), doctorB.getId(), date, 11, false);

        appointmentService.cancelAppointment(original.bookingId());

        List<AppointmentView> doctorAAppointments = appointmentService.getDoctorAppointmentsForDay(doctorA.getId(), date);
        assertEquals(1, doctorAAppointments.size());
        assertEquals(waitlistedNext.getId(), doctorAAppointments.get(0).patientId());
    }

    @Test
    void shouldSearchOnlyActiveAppointments() {
        Doctor doctor = appointmentService.registerDoctor("SearchDoc", "Cardiology");
        Patient patient = appointmentService.registerPatient("SearchPatient");
        LocalDate date = LocalDate.of(2026, 4, 6);

        appointmentService.declareAvailability(doctor.getId(), date, List.of(14));
        BookingOutcome booking = appointmentService.bookAppointment(patient.getId(), doctor.getId(), date, 14, false);

        assertEquals(1, appointmentService.searchAppointments("SearchDoc", "SearchPatient").size());
        appointmentService.cancelAppointment(booking.bookingId());
        assertEquals(0, appointmentService.searchAppointments("SearchDoc", "SearchPatient").size());
    }

    @Test
    void shouldThrowWhenCancelBookingDoesNotExist() {
        assertThrows(NoSuchElementException.class, () -> appointmentService.cancelAppointment(99999L));
    }

    @Test
    void shouldAllowOnlyOneWinnerUnderConcurrentBookingRace() throws Exception {
        Doctor doctor = appointmentService.registerDoctor("ConcurrentDoc", "Cardiology");
        Patient patientA = appointmentService.registerPatient("RaceA");
        Patient patientB = appointmentService.registerPatient("RaceB");
        LocalDate date = LocalDate.of(2026, 4, 6);
        appointmentService.declareAvailability(doctor.getId(), date, List.of(15));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<String> bookForA = () -> {
            ready.countDown();
            start.await(2, TimeUnit.SECONDS);
            return appointmentService.bookAppointment(patientA.getId(), doctor.getId(), date, 15, true).result();
        };
        Callable<String> bookForB = () -> {
            ready.countDown();
            start.await(2, TimeUnit.SECONDS);
            return appointmentService.bookAppointment(patientB.getId(), doctor.getId(), date, 15, true).result();
        };

        Future<String> a = executor.submit(bookForA);
        Future<String> b = executor.submit(bookForB);
        ready.await(2, TimeUnit.SECONDS);
        start.countDown();

        String resultA = a.get(5, TimeUnit.SECONDS);
        String resultB = b.get(5, TimeUnit.SECONDS);
        executor.shutdownNow();

        assertTrue(List.of(resultA, resultB).contains("BOOKED"));
        assertTrue(List.of(resultA, resultB).contains("WAITLISTED"));
        assertEquals(1, appointmentService.getDoctorAppointmentsForDay(doctor.getId(), date).size());
    }
}
