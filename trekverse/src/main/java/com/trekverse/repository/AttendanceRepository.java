package com.trekverse.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.Attendance;
import com.trekverse.entity.AttendanceStatus;

@Repository
public interface AttendanceRepository
        extends JpaRepository<Attendance, Long> {

    List<Attendance> findByEnrollmentId(Long enrollmentId);

    List<Attendance> findByAttendanceDate(
            LocalDate attendanceDate
    );

    List<Attendance> findByEnrollmentIdAndAttendanceDate(
            Long enrollmentId,
            LocalDate attendanceDate
    );

    long countByEnrollmentIdAndStatus(
            Long enrollmentId,
            AttendanceStatus status
    );

    boolean existsByEnrollmentIdAndAttendanceDate(
            Long enrollmentId,
            LocalDate attendanceDate
    );

    boolean existsByEnrollmentIdAndAttendanceDateAndAttendanceIdNot(
            Long enrollmentId,
            LocalDate attendanceDate,
            Long attendanceId
    );
}