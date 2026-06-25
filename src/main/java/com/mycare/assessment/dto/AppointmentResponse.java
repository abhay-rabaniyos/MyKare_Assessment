package com.mycare.assessment.dto;

import com.mycare.assessment.domain.Appointment;
import com.mycare.assessment.domain.AppointmentStatus;
import com.mycare.assessment.domain.ProcessingStatus;
import java.time.Instant;
import java.time.LocalDateTime;

public record AppointmentResponse(
        Long id,
        Long doctorId,
        LocalDateTime slotStart,
        LocalDateTime slotEnd,
        AppointmentStatus status,
        ProcessingStatus processingStatus,
        Instant createdAt,
        Instant updatedAt
) {
    public static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getDoctorId(),
                appointment.getSlotStart(),
                appointment.getSlotEnd(),
                appointment.getStatus(),
                appointment.getProcessingStatus(),
                appointment.getCreatedAt(),
                appointment.getUpdatedAt());
    }
}
