
package com.trekverse.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.Faculty;
import com.trekverse.entity.User;
import com.trekverse.service.FacultyService;
import com.trekverse.service.UserService;
import com.trekverse.service.AdminFacultyService;
import com.trekverse.service.AdminFacultyService.FacultyRequest;
import com.trekverse.service.AdminFacultyService.FacultyResponse;

@RestController
@RequestMapping("/api/admin/faculty")
@PreAuthorize("hasRole('ADMIN')")
public class FacultyRegistrationController {

    private final UserService userService;
    private final FacultyService facultyService;
    private final AdminFacultyService adminFacultyService;

    public FacultyRegistrationController(
            UserService userService,
            FacultyService facultyService,
            AdminFacultyService adminFacultyService) {

        this.userService = userService;
        this.facultyService = facultyService;
        this.adminFacultyService = adminFacultyService;
    }

    // CREATE FACULTY
    @PostMapping
    public ResponseEntity<?> createFaculty(
            @RequestBody Map<String, String> request) {

        String fullName = request.get("fullName");
        String email = request.get("email");
        String password = request.get("password");
        String employeeCode = request.get("employeeCode");

        Long departmentId;

        try {
            departmentId = Long.parseLong(request.get("departmentId"));
        } catch (Exception exception) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid department ID"));
        }

        if (fullName == null || fullName.isBlank()
                || email == null || email.isBlank()
                || password == null || password.length() < 8
                || employeeCode == null || employeeCode.isBlank()) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Provide valid name, email, password (minimum 8 characters), and employee code"));
        }

        User user = userService.registerUser(
                fullName.trim(),
                email.trim(),
                password,
                "FACULTY"
        );

        Faculty faculty = new Faculty();
        faculty.setUserId(user.getUserId());
        faculty.setDepartmentId(departmentId);
        faculty.setEmployeeCode(employeeCode.trim());

        Faculty savedFaculty = facultyService.saveFaculty(faculty);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                        "message", "Faculty account created successfully",
                        "userId", user.getUserId(),
                        "facultyId", savedFaculty.getFacultyId(),
                        "fullName", user.getFullName(),
                        "email", user.getEmail(),
                        "role", user.getRole()
                ));
    }

    // GET ALL FACULTY
    @GetMapping
    public List<FacultyResponse> getAllFaculty() {
        return adminFacultyService.getAll();
    }

    // UPDATE FACULTY
    @PutMapping("/{facultyId}")
    public FacultyResponse updateFaculty(
            @PathVariable Long facultyId,
            @RequestBody FacultyRequest request) {

        return adminFacultyService.update(facultyId, request);
    }

    // DELETE FACULTY
    @DeleteMapping("/{facultyId}")
    public ResponseEntity<?> deleteFaculty(
            @PathVariable Long facultyId) {

        adminFacultyService.delete(facultyId);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Faculty and login account deleted successfully"
                )
        );
    }
}
