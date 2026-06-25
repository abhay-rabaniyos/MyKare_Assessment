package com.mycare.assessment.controller;

import com.mycare.assessment.domain.AppUser;
import com.mycare.assessment.dto.AppointmentResponse;
import com.mycare.assessment.dto.CreateAppointmentRequest;
import com.mycare.assessment.dto.SlotResponse;
import com.mycare.assessment.security.CurrentUser;
import com.mycare.assessment.service.AppointmentService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final CurrentUser currentUser;

    public AppointmentController(AppointmentService appointmentService, CurrentUser currentUser) {
        this.appointmentService = appointmentService;
        this.currentUser = currentUser;
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    AppointmentResponse create(@Valid @RequestBody CreateAppointmentRequest request, Authentication authentication) {
        AppUser user = currentUser.require(authentication);
        return appointmentService.create(user, request);
    }

    @PatchMapping("/appointments/{appointmentId}/cancel")
    AppointmentResponse cancel(@PathVariable Long appointmentId, Authentication authentication) {
        AppUser user = currentUser.require(authentication);
        return appointmentService.cancel(user, appointmentId);
    }

    @GetMapping("/appointments/me")
    List<AppointmentResponse> mine(Authentication authentication) {
        AppUser user = currentUser.require(authentication);
        return appointmentService.mine(user);
    }

    @GetMapping("/slots")
    List<SlotResponse> slots(@RequestParam Long doctorId,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return appointmentService.slots(doctorId, date);
    }
}
