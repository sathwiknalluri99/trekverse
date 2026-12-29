
package com.trekverse.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.Faculty;

@Repository
public interface FacultyRepository extends JpaRepository<Faculty, Long> {

    Optional<Faculty> findByUserId(Long userId);

    Optional<Faculty> findByEmployeeCode(String employeeCode);

    boolean existsByUserId(Long userId);

    boolean existsByEmployeeCode(String employeeCode);

    boolean existsByEmployeeCodeAndFacultyIdNot(
            String employeeCode, Long facultyId);
}
