
package com.trekverse.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.Attendance;
import com.trekverse.entity.AttendanceStatus;
import com.trekverse.repository.AttendanceRepository;
import com.trekverse.repository.StudentEnrollmentRepository;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentEnrollmentRepository enrollmentRepository;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentEnrollmentRepository enrollmentRepository) {

        this.attendanceRepository = attendanceRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional
    public Attendance saveAttendance(Attendance attendance) {

        validateAttendance(attendance);

        if (!enrollmentRepository.existsById(
                attendance.getEnrollmentId())) {
            throw new IllegalArgumentException(
                    "Student enrollment not found.");
        }

        boolean alreadyExists =
                attendanceRepository.existsByEnrollmentIdAndAttendanceDate(
                        attendance.getEnrollmentId(),
                        attendance.getAttendanceDate());

        if (alreadyExists) {
            throw new IllegalArgumentException(
                    "Attendance already recorded for this enrollment and date.");
        }

        return attendanceRepository.save(attendance);
    }

    @Transactional(readOnly = true)
    public List<Attendance> getAllAttendance() {
        return attendanceRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Attendance getAttendanceById(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid attendance ID.");
        }

        return attendanceRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Attendance not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Attendance> getByEnrollmentId(Long enrollmentId) {

        validateEnrollment(enrollmentId);

        return attendanceRepository.findByEnrollmentId(enrollmentId);
    }

    @Transactional
    public Attendance updateAttendance(
            Long id, Attendance updatedAttendance) {

        Attendance existing = getAttendanceById(id);

        validateAttendance(updatedAttendance);

        if (!enrollmentRepository.existsById(
                updatedAttendance.getEnrollmentId())) {
            throw new IllegalArgumentException(
                    "Student enrollment not found.");
        }

        boolean duplicate =
                attendanceRepository
                        .existsByEnrollmentIdAndAttendanceDateAndAttendanceIdNot(
                                updatedAttendance.getEnrollmentId(),
                                updatedAttendance.getAttendanceDate(),
                                id);

        if (duplicate) {
            throw new IllegalArgumentException(
                    "Another attendance record already exists for this enrollment and date.");
        }

        existing.setEnrollmentId(updatedAttendance.getEnrollmentId());
        existing.setAttendanceDate(updatedAttendance.getAttendanceDate());
        existing.setStatus(updatedAttendance.getStatus());

        return attendanceRepository.save(existing);
    }

    @Transactional
    public void deleteAttendance(Long id) {

        Attendance attendance = getAttendanceById(id);
        attendanceRepository.delete(attendance);
    }

    @Transactional(readOnly = true)
    public long countByEnrollmentAndStatus(
            Long enrollmentId, AttendanceStatus status) {

        validateEnrollment(enrollmentId);

        if (status == null) {
            throw new IllegalArgumentException(
                    "Attendance status is required.");
        }

        return attendanceRepository.countByEnrollmentIdAndStatus(
                enrollmentId, status);
    }

    private void validateAttendance(Attendance attendance) {

        if (attendance == null) {
            throw new IllegalArgumentException(
                    "Attendance details are required.");
        }

        if (attendance.getEnrollmentId() == null
                || attendance.getEnrollmentId() <= 0) {
            throw new IllegalArgumentException(
                    "Valid enrollment ID is required.");
        }

        if (attendance.getAttendanceDate() == null) {
            throw new IllegalArgumentException(
                    "Attendance date is required.");
        }

        if (attendance.getAttendanceDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Attendance date cannot be in the future.");
        }

        if (attendance.getStatus() == null) {
            throw new IllegalArgumentException(
                    "Attendance status is required.");
        }
    }

    private void validateEnrollment(Long enrollmentId) {

        if (enrollmentId == null || enrollmentId <= 0) {
            throw new IllegalArgumentException(
                    "Valid enrollment ID is required.");
        }

        if (!enrollmentRepository.existsById(enrollmentId)) {
            throw new IllegalArgumentException(
                    "Student enrollment not found.");
        }
    }
}
