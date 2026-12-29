
package com.trekverse.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.trekverse.entity.Department;
import com.trekverse.repository.DepartmentRepository;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    // CREATE: Save a new department
    public Department saveDepartment(Department department) {
        return departmentRepository.save(department);
    }

    // READ: Get all departments
    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    // READ: Get department by ID
    public Department getDepartmentById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() ->
                    new RuntimeException("Department not found with ID: " + id));
    }

    // UPDATE: Update an existing department
    public Department updateDepartment(Long id, Department updatedDepartment) {

        Department existingDepartment = getDepartmentById(id);

        existingDepartment.setDepartmentName(
                updatedDepartment.getDepartmentName());

        existingDepartment.setDepartmentCode(
                updatedDepartment.getDepartmentCode());

        return departmentRepository.save(existingDepartment);
    }

    // DELETE: Delete a department
    public void deleteDepartment(Long id) {

        Department department = getDepartmentById(id);

        departmentRepository.delete(department);
    }
}
