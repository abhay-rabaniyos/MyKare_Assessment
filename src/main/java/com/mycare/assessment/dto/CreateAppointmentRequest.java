package com.mycare.assessment.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record CreateAppointmentRequest(
        @NotNull Long doctorId,
        @NotNull @Future LocalDateTime slotStart
) {
}
