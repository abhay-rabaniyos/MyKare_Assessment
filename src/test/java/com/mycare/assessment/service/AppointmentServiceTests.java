package com.mycare.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mycare.assessment.domain.AppUser;
import com.mycare.assessment.dto.CreateAppointmentRequest;
import com.mycare.assessment.repository.AppointmentLogRepository;
import com.mycare.assessment.repository.AppointmentRepository;
import com.mycare.assessment.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AppointmentServiceTests {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentLogRepository appointmentLogRepository;

    @Autowired
    private UserRepository userRepository;

    @MockBean
    private AppointmentEventPublisher appointmentEventPublisher;

    private AppUser user;

    @BeforeEach
    void setUp() {
        appointmentLogRepository.deleteAll();
        appointmentRepository.deleteAll();
        userRepository.deleteAll();
        user = new AppUser();
        user.setFullName("Assessment User");
        user.setEmail("assessment@example.com");
        user.setPasswordHash("hash");
        user = userRepository.save(user);
    }

    @Test
    void createsAppointmentForAvailableSlot() {
        LocalDateTime slot = LocalDateTime.of(LocalDate.now().plusDays(2), LocalTime.of(9, 0));

        var response = appointmentService.create(user, new CreateAppointmentRequest(1L, slot));

        assertThat(response.id()).isNotNull();
        assertThat(response.doctorId()).isEqualTo(1L);
        assertThat(response.slotEnd()).isEqualTo(slot.plusMinutes(30));
    }

    @Test
    void rejectsDuplicateActiveBooking() {
        LocalDateTime slot = LocalDateTime.of(LocalDate.now().plusDays(2), LocalTime.of(10, 0));
        appointmentService.create(user, new CreateAppointmentRequest(1L, slot));

        assertThatThrownBy(() -> appointmentService.create(user, new CreateAppointmentRequest(1L, slot)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Slot is already booked");
    }
}
