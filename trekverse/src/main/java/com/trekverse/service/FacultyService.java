
package com.trekverse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.Department;
import com.trekverse.entity.Faculty;
import com.trekverse.entity.User;
import com.trekverse.repository.DepartmentRepository;
import com.trekverse.repository.FacultyRepository;
import com.trekverse.repository.UserRepository;

@Service
public class FacultyService {

    private final FacultyRepository facultyRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;

    public FacultyService(
            FacultyRepository facultyRepository,
            UserRepository userRepository,
            DepartmentRepository departmentRepository) {

        this.facultyRepository = facultyRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
    }

    // CREATE: Add faculty
    @Transactional
    public Faculty saveFaculty(Faculty faculty) {

        validateFaculty(faculty);

        String employeeCode = faculty.getEmployeeCode().trim();

        if (facultyRepository.existsByEmployeeCode(employeeCode)) {
            throw new IllegalArgumentException(
                    "Employee code already exists.");
        }

        if (facultyRepository.existsByUserId(faculty.getUserId())) {
            throw new IllegalArgumentException(
                    "Faculty profile already exists for this user.");
        }

        validateFacultyUser(faculty.getUserId());
        validateDepartment(faculty.getDepartmentId());

        faculty.setEmployeeCode(employeeCode);

        return facultyRepository.save(faculty);
    }

    // READ: Get all faculty
    @Transactional(readOnly = true)
    public List<Faculty> getAllFaculty() {
        return facultyRepository.findAll();
    }

    // READ: Get faculty by ID
    @Transactional(readOnly = true)
    public Faculty getFacultyById(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid faculty ID.");
        }

        return facultyRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Faculty not found with ID: " + id));
    }

    // UPDATE: Update faculty
    @Transactional
    public Faculty updateFaculty(Long id, Faculty updatedFaculty) {

        validateFaculty(updatedFaculty);

        Faculty existingFaculty = getFacultyById(id);

        if (!existingFaculty.getUserId().equals(
                updatedFaculty.getUserId())) {

            throw new IllegalArgumentException(
                    "The linked user account cannot be changed.");
        }

        String newEmployeeCode =
                updatedFaculty.getEmployeeCode().trim();

        if (facultyRepository.existsByEmployeeCodeAndFacultyIdNot(
                newEmployeeCode, id)) {

            throw new IllegalArgumentException(
                    "Employee code already exists.");
        }

        validateDepartment(updatedFaculty.getDepartmentId());

        existingFaculty.setDepartmentId(
                updatedFaculty.getDepartmentId());

        existingFaculty.setEmployeeCode(newEmployeeCode);

        return facultyRepository.save(existingFaculty);
    }

    // DELETE: Delete faculty
    @Transactional
    public void deleteFaculty(Long id) {

        Faculty faculty = getFacultyById(id);

        facultyRepository.delete(faculty);
    }

    // Validate faculty details
    private void validateFaculty(Faculty faculty) {

        if (faculty == null) {
            throw new IllegalArgumentException(
                    "Faculty details are required.");
        }

        if (faculty.getUserId() == null || faculty.getUserId() <= 0) {
            throw new IllegalArgumentException(
                    "Valid user ID is required.");
        }

        if (faculty.getDepartmentId() == null
                || faculty.getDepartmentId() <= 0) {

            throw new IllegalArgumentException(
                    "Valid department ID is required.");
        }

        if (faculty.getEmployeeCode() == null
                || faculty.getEmployeeCode().isBlank()) {

            throw new IllegalArgumentException(
                    "Employee code is required.");
        }

        if (faculty.getEmployeeCode().trim().length() > 30) {
            throw new IllegalArgumentException(
                    "Employee code cannot exceed 30 characters.");
        }
    }

    // Validate linked user account
    private void validateFacultyUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Linked user account not found."));

        if (!"FACULTY".equalsIgnoreCase(user.getRole())) {
            throw new IllegalArgumentException(
                    "The linked user must have the FACULTY role.");
        }

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException(
                    "The linked user account is inactive.");
        }
    }

    // Validate department
    private void validateDepartment(Long departmentId) {

        departmentRepository.findById(departmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Department not found with ID: "
                                        + departmentId));
    }
}
