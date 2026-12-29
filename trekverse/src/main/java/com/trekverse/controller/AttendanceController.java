
package com.trekverse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.Attendance;
import com.trekverse.entity.AttendanceStatus;
import com.trekverse.service.AttendanceService;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Attendance addAttendance(@RequestBody Attendance attendance) {
        return attendanceService.saveAttendance(attendance);
    }

    @GetMapping
    public List<Attendance> getAllAttendance() {
        return attendanceService.getAllAttendance();
    }

    @GetMapping("/{id}")
    public Attendance getAttendanceById(@PathVariable Long id) {
        return attendanceService.getAttendanceById(id);
    }

    @GetMapping("/enrollment/{enrollmentId}")
    public List<Attendance> getByEnrollmentId(
            @PathVariable Long enrollmentId) {
        return attendanceService.getByEnrollmentId(enrollmentId);
    }

    @GetMapping("/enrollment/{enrollmentId}/count")
    public long countAttendance(
            @PathVariable Long enrollmentId,
            @RequestParam AttendanceStatus status) {
        return attendanceService.countByEnrollmentAndStatus(
                enrollmentId, status);
    }

    @PutMapping("/{id}")
    public Attendance updateAttendance(
            @PathVariable Long id,
            @RequestBody Attendance attendance) {
        return attendanceService.updateAttendance(id, attendance);
    }

    @DeleteMapping("/{id}")
    public String deleteAttendance(@PathVariable Long id) {
        attendanceService.deleteAttendance(id);
        return "Attendance deleted successfully";
    }
}
