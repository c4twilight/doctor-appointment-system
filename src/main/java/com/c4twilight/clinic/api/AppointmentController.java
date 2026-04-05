package com.c4twilight.clinic.api;

import com.c4twilight.clinic.api.request.BookAppointmentRequest;
import com.c4twilight.clinic.service.AppointmentService;
import com.c4twilight.clinic.service.dto.AppointmentView;
import com.c4twilight.clinic.service.dto.BookingOutcome;
import com.c4twilight.clinic.service.dto.CancelOutcome;
import com.c4twilight.clinic.service.dto.SlotView;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping("/slots/available")
    public List<SlotView> showAvailability(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return appointmentService.showAvailability(date);
    }

    @PostMapping("/appointments/book")
    public BookingOutcome bookAppointment(@Valid @RequestBody BookAppointmentRequest request) {
        return appointmentService.bookAppointment(
                request.patientId(),
                request.doctorId(),
                request.date(),
                request.startHour(),
                request.joinWaitlist()
        );
    }

    @PostMapping("/appointments/{bookingId}/cancel")
    public CancelOutcome cancelAppointment(@PathVariable Long bookingId) {
        return appointmentService.cancelAppointment(bookingId);
    }

    @GetMapping("/appointments/search")
    public List<AppointmentView> searchAppointments(
            @RequestParam(required = false) String doctorName,
            @RequestParam(required = false) String patientName
    ) {
        return appointmentService.searchAppointments(doctorName, patientName);
    }

    @GetMapping("/appointments/doctor/{doctorId}")
    public List<AppointmentView> doctorAppointments(
            @PathVariable Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return appointmentService.getDoctorAppointmentsForDay(doctorId, date);
    }

    @GetMapping("/appointments/patient/{patientId}")
    public List<AppointmentView> patientAppointments(
            @PathVariable Long patientId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return appointmentService.getPatientAppointmentsForDay(patientId, date);
    }
}
