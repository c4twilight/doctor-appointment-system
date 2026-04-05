package com.c4twilight.clinic.service;

import com.c4twilight.clinic.domain.Appointment;
import com.c4twilight.clinic.domain.AppointmentStatus;
import com.c4twilight.clinic.domain.Doctor;
import com.c4twilight.clinic.domain.DoctorAvailabilitySlot;
import com.c4twilight.clinic.domain.Patient;
import com.c4twilight.clinic.domain.SlotStatus;
import com.c4twilight.clinic.domain.WaitlistEntry;
import com.c4twilight.clinic.domain.WaitlistStatus;
import com.c4twilight.clinic.repository.AppointmentRepository;
import com.c4twilight.clinic.repository.DoctorAvailabilitySlotRepository;
import com.c4twilight.clinic.repository.DoctorRepository;
import com.c4twilight.clinic.repository.PatientRepository;
import com.c4twilight.clinic.repository.WaitlistRepository;
import com.c4twilight.clinic.service.dto.AppointmentView;
import com.c4twilight.clinic.service.dto.BookingOutcome;
import com.c4twilight.clinic.service.dto.CancelOutcome;
import com.c4twilight.clinic.service.dto.SlotView;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private static final int START_HOUR = 9;
    private static final int END_HOUR = 21;

    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorAvailabilitySlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;
    private final WaitlistRepository waitlistRepository;

    public AppointmentService(
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            DoctorAvailabilitySlotRepository slotRepository,
            AppointmentRepository appointmentRepository,
            WaitlistRepository waitlistRepository
    ) {
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.slotRepository = slotRepository;
        this.appointmentRepository = appointmentRepository;
        this.waitlistRepository = waitlistRepository;
    }

    @Transactional
    public Doctor registerDoctor(String name, String specialization) {
        doctorRepository.findByNameIgnoreCase(name).ifPresent(doctor -> {
            throw new IllegalStateException("Doctor with this name already exists.");
        });
        return doctorRepository.save(new Doctor(name.trim(), specialization.trim(), LocalDateTime.now()));
    }

    @Transactional
    public Patient registerPatient(String name) {
        patientRepository.findByNameIgnoreCase(name).ifPresent(patient -> {
            throw new IllegalStateException("Patient with this name already exists.");
        });
        return patientRepository.save(new Patient(name.trim(), LocalDateTime.now()));
    }

    @Transactional
    public int declareAvailability(Long doctorId, LocalDate date, List<Integer> startHours) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new NoSuchElementException("Doctor not found."));

        int created = 0;
        for (Integer hour : startHours) {
            validateStartHour(hour);
            LocalDateTime slotStart = date.atTime(hour, 0);
            LocalDateTime slotEnd = slotStart.plusHours(1);

            if (!slotRepository.existsByDoctorIdAndStartTime(doctorId, slotStart)) {
                DoctorAvailabilitySlot slot = new DoctorAvailabilitySlot(
                        doctor,
                        slotStart,
                        slotEnd,
                        SlotStatus.AVAILABLE
                );
                slotRepository.save(slot);
                created++;
            }
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<SlotView> showAvailability(LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        return slotRepository.findDaySlotsByStatus(dayStart, dayEnd, SlotStatus.AVAILABLE)
                .stream()
                .map(this::toSlotView)
                .toList();
    }

    @Transactional
    public BookingOutcome bookAppointment(
            Long patientId,
            Long doctorId,
            LocalDate date,
            int startHour,
            boolean joinWaitlist
    ) {
        validateStartHour(startHour);
        LocalDateTime slotStart = date.atTime(startHour, 0);

        DoctorAvailabilitySlot slot = slotRepository.findForUpdateByDoctorAndStartTime(doctorId, slotStart)
                .orElseThrow(() -> new NoSuchElementException("Slot not declared by doctor."));

        Patient patient = patientRepository.findByIdForUpdate(patientId)
                .orElseThrow(() -> new NoSuchElementException("Patient not found."));

        if (appointmentRepository.existsByPatientIdAndSlot_StartTimeAndStatus(
                patient.getId(),
                slotStart,
                AppointmentStatus.ACTIVE
        )) {
            throw new IllegalStateException("Patient already has another appointment in this time slot.");
        }

        if (slot.getStatus() == SlotStatus.AVAILABLE) {
            slot.setStatus(SlotStatus.BOOKED);
            Appointment appointment = appointmentRepository.save(new Appointment(
                    slot.getDoctor(),
                    patient,
                    slot,
                    AppointmentStatus.ACTIVE,
                    LocalDateTime.now()
            ));
            return new BookingOutcome("BOOKED", appointment.getId(), "Booked successfully.");
        }

        if (!joinWaitlist) {
            throw new IllegalStateException("Slot is already booked. Set joinWaitlist=true to queue.");
        }

        if (waitlistRepository.existsByDoctorIdAndPatientIdAndSlotStartTimeAndStatus(
                doctorId,
                patientId,
                slotStart,
                WaitlistStatus.ACTIVE
        )) {
            throw new IllegalStateException("Patient is already in waitlist for this doctor slot.");
        }

        long nextPosition = waitlistRepository.findMaxPosition(doctorId, slotStart, WaitlistStatus.ACTIVE) + 1;
        waitlistRepository.save(new WaitlistEntry(
                slot.getDoctor(),
                patient,
                slotStart,
                nextPosition,
                WaitlistStatus.ACTIVE,
                LocalDateTime.now()
        ));
        return new BookingOutcome("WAITLISTED", null, "Slot busy. Patient added to waitlist.");
    }

    @Transactional
    public CancelOutcome cancelAppointment(Long bookingId) {
        Appointment appointment = appointmentRepository.findForUpdateByIdAndStatus(bookingId, AppointmentStatus.ACTIVE)
                .orElseThrow(() -> new NoSuchElementException("Active booking not found."));

        appointment.cancel(LocalDateTime.now());
        DoctorAvailabilitySlot slot = appointment.getSlot();

        boolean reassigned = tryAssignSlotToWaitlistedPatient(slot);
        if (!reassigned) {
            slot.setStatus(SlotStatus.AVAILABLE);
        }
        return new CancelOutcome(bookingId, reassigned);
    }

    @Transactional(readOnly = true)
    public List<AppointmentView> searchAppointments(String doctorName, String patientName) {
        return appointmentRepository.searchActiveAppointments(
                        normalize(doctorName),
                        normalize(patientName),
                        AppointmentStatus.ACTIVE
                )
                .stream()
                .map(this::toAppointmentView)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentView> getDoctorAppointmentsForDay(Long doctorId, LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        return appointmentRepository.findDoctorDayAppointments(doctorId, dayStart, dayEnd, AppointmentStatus.ACTIVE)
                .stream()
                .map(this::toAppointmentView)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentView> getPatientAppointmentsForDay(Long patientId, LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        return appointmentRepository.findPatientDayAppointments(patientId, dayStart, dayEnd, AppointmentStatus.ACTIVE)
                .stream()
                .map(this::toAppointmentView)
                .toList();
    }

    private boolean tryAssignSlotToWaitlistedPatient(DoctorAvailabilitySlot slot) {
        List<WaitlistEntry> entries = new ArrayList<>(waitlistRepository.findEntriesForUpdate(
                slot.getDoctor().getId(),
                slot.getStartTime(),
                WaitlistStatus.ACTIVE
        ));

        for (WaitlistEntry entry : entries) {
            Patient candidate = patientRepository.findByIdForUpdate(entry.getPatient().getId())
                    .orElseThrow(() -> new NoSuchElementException("Waitlisted patient not found."));

            if (appointmentRepository.existsByPatientIdAndSlot_StartTimeAndStatus(
                    candidate.getId(),
                    slot.getStartTime(),
                    AppointmentStatus.ACTIVE
            )) {
                entry.setStatus(WaitlistStatus.SKIPPED);
                continue;
            }

            appointmentRepository.save(new Appointment(
                    slot.getDoctor(),
                    candidate,
                    slot,
                    AppointmentStatus.ACTIVE,
                    LocalDateTime.now()
            ));
            entry.setStatus(WaitlistStatus.PROMOTED);
            slot.setStatus(SlotStatus.BOOKED);
            return true;
        }

        return false;
    }

    private void validateStartHour(int startHour) {
        if (startHour < START_HOUR || startHour >= END_HOUR) {
            throw new IllegalArgumentException("Start hour must be between 9 and 20 for 1-hour slots.");
        }
    }

    private SlotView toSlotView(DoctorAvailabilitySlot slot) {
        return new SlotView(
                slot.getDoctor().getId(),
                slot.getDoctor().getName(),
                slot.getDoctor().getSpecialization(),
                slot.getStartTime(),
                slot.getEndTime()
        );
    }

    private AppointmentView toAppointmentView(Appointment appointment) {
        return new AppointmentView(
                appointment.getId(),
                appointment.getDoctor().getId(),
                appointment.getDoctor().getName(),
                appointment.getPatient().getId(),
                appointment.getPatient().getName(),
                appointment.getSlot().getStartTime(),
                appointment.getSlot().getEndTime()
        );
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
