package com.c4twilight.clinic.api;

import com.c4twilight.clinic.api.request.DeclareAvailabilityRequest;
import com.c4twilight.clinic.api.request.RegisterDoctorRequest;
import com.c4twilight.clinic.domain.Doctor;
import com.c4twilight.clinic.service.AppointmentService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final AppointmentService appointmentService;

    public DoctorController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> registerDoctor(@Valid @RequestBody RegisterDoctorRequest request) {
        Doctor doctor = appointmentService.registerDoctor(request.name(), request.specialization());
        return Map.of(
                "doctorId", doctor.getId(),
                "message", "Welcome Dr. " + doctor.getName() + " !!"
        );
    }

    @PostMapping("/{doctorId}/availability")
    public Map<String, Object> declareAvailability(
            @PathVariable Long doctorId,
            @Valid @RequestBody DeclareAvailabilityRequest request
    ) {
        int created = appointmentService.declareAvailability(doctorId, request.date(), request.startHours());
        return Map.of(
                "doctorId", doctorId,
                "slotsAdded", created
        );
    }
}
