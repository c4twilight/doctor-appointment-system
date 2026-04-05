package com.c4twilight.clinic.api;

import com.c4twilight.clinic.api.request.RegisterPatientRequest;
import com.c4twilight.clinic.domain.Patient;
import com.c4twilight.clinic.service.AppointmentService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final AppointmentService appointmentService;

    public PatientController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> registerPatient(@Valid @RequestBody RegisterPatientRequest request) {
        Patient patient = appointmentService.registerPatient(request.name());
        return Map.of(
                "patientId", patient.getId(),
                "message", "Welcome " + patient.getName() + " !!"
        );
    }
}
