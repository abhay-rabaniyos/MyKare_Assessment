package com.mycare.assessment.repository;

import com.mycare.assessment.domain.Appointment;
import com.mycare.assessment.domain.AppointmentStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByUserIdOrderBySlotStartDesc(Long userId);

    boolean existsByDoctorIdAndSlotStartAndSlotEndAndStatus(
            Long doctorId, LocalDateTime slotStart, LocalDateTime slotEnd, AppointmentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select a from Appointment a
            where a.doctorId = :doctorId
              and a.slotStart = :slotStart
              and a.slotEnd = :slotEnd
              and a.status = com.mycare.assessment.domain.AppointmentStatus.BOOKED
            """)
    List<Appointment> lockBookedSlot(@Param("doctorId") Long doctorId,
                                     @Param("slotStart") LocalDateTime slotStart,
                                     @Param("slotEnd") LocalDateTime slotEnd);

    @Query("""
            select a from Appointment a
            where a.doctorId = :doctorId
              and a.slotStart >= :dayStart
              and a.slotStart < :nextDayStart
              and a.status = com.mycare.assessment.domain.AppointmentStatus.BOOKED
            """)
    List<Appointment> findBookedSlots(@Param("doctorId") Long doctorId,
                                      @Param("dayStart") LocalDateTime dayStart,
                                      @Param("nextDayStart") LocalDateTime nextDayStart);
}
