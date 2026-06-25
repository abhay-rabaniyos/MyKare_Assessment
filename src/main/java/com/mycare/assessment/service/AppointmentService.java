package com.mycare.assessment.service;

import com.mycare.assessment.domain.AppUser;
import com.mycare.assessment.domain.Appointment;
import com.mycare.assessment.domain.AppointmentLog;
import com.mycare.assessment.domain.AppointmentStatus;
import com.mycare.assessment.domain.ProcessingStatus;
import com.mycare.assessment.dto.AppointmentResponse;
import com.mycare.assessment.dto.CreateAppointmentRequest;
import com.mycare.assessment.dto.SlotResponse;
import com.mycare.assessment.event.AppointmentCreatedEvent;
import com.mycare.assessment.exception.ResourceNotFoundException;
import com.mycare.assessment.repository.AppointmentLogRepository;
import com.mycare.assessment.repository.AppointmentRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private static final int SLOT_MINUTES = 30;

    private final AppointmentRepository appointmentRepository;
    private final AppointmentLogRepository appointmentLogRepository;
    private final AppointmentEventPublisher eventPublisher;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              AppointmentLogRepository appointmentLogRepository,
                              AppointmentEventPublisher eventPublisher) {
        this.appointmentRepository = appointmentRepository;
        this.appointmentLogRepository = appointmentLogRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public AppointmentResponse create(AppUser user, CreateAppointmentRequest request) {
        LocalDateTime slotStart = normalize(request.slotStart());
        LocalDateTime slotEnd = slotStart.plusMinutes(SLOT_MINUTES);

        if (slotStart.toLocalTime().isBefore(LocalTime.of(9, 0)) || !slotEnd.toLocalTime().isBefore(LocalTime.of(18, 0))) {
            throw new IllegalStateException("Appointments are available between 09:00 and 17:30");
        }
        if (!appointmentRepository.lockBookedSlot(request.doctorId(), slotStart, slotEnd).isEmpty()
                || appointmentRepository.existsByDoctorIdAndSlotStartAndSlotEndAndStatus(
                request.doctorId(), slotStart, slotEnd, AppointmentStatus.BOOKED)) {
            throw new IllegalStateException("Slot is already booked");
        }

        Appointment appointment = new Appointment();
        appointment.setUser(user);
        appointment.setDoctorId(request.doctorId());
        appointment.setSlotStart(slotStart);
        appointment.setSlotEnd(slotEnd);
        Appointment saved = appointmentRepository.saveAndFlush(appointment);
        appointmentLogRepository.save(new AppointmentLog(saved, "BOOKED", "Appointment booked by user"));

        eventPublisher.publishCreated(new AppointmentCreatedEvent(
                saved.getId(), user.getId(), user.getEmail(), saved.getDoctorId(), saved.getSlotStart(), saved.getSlotEnd()));
        return AppointmentResponse.from(saved);
    }

    @Transactional
    public AppointmentResponse cancel(AppUser user, Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (!appointment.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Appointment not found");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            return AppointmentResponse.from(appointment);
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setProcessingStatus(ProcessingStatus.PROCESSED);
        appointmentLogRepository.save(new AppointmentLog(appointment, "CANCELLED", "Appointment cancelled by user"));
        return AppointmentResponse.from(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> mine(AppUser user) {
        return appointmentRepository.findByUserIdOrderBySlotStartDesc(user.getId())
                .stream()
                .map(AppointmentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> slots(Long doctorId, LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        Set<LocalDateTime> booked = new HashSet<>(appointmentRepository.findBookedSlots(doctorId, dayStart, dayStart.plusDays(1))
                .stream()
                .map(Appointment::getSlotStart)
                .toList());
        return java.util.stream.IntStream.range(0, 18)
                .mapToObj(i -> LocalDateTime.of(date, LocalTime.of(9, 0)).plusMinutes((long) i * SLOT_MINUTES))
                .map(start -> new SlotResponse(start, start.plusMinutes(SLOT_MINUTES), !booked.contains(start)))
                .toList();
    }

    private LocalDateTime normalize(LocalDateTime slotStart) {
        if (slotStart.getMinute() % SLOT_MINUTES != 0 || slotStart.getSecond() != 0 || slotStart.getNano() != 0) {
            throw new IllegalStateException("Slot must start on a 30 minute boundary");
        }
        return slotStart.withSecond(0).withNano(0);
    }
}
