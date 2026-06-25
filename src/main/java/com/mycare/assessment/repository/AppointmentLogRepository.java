package com.mycare.assessment.repository;

import com.mycare.assessment.domain.AppointmentLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentLogRepository extends JpaRepository<AppointmentLog, Long> {
}
