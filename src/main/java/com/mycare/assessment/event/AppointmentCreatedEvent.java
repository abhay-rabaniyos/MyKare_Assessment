package com.mycare.assessment.event;

import java.time.LocalDateTime;

public record AppointmentCreatedEvent(
        Long appointmentId,
        Long userId,
        String userEmail,
        Long doctorId,
        LocalDateTime slotStart,
        LocalDateTime slotEnd
) {
}
