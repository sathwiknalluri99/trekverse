
package com.trekverse.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.Intervention;

@Repository
public interface InterventionRepository
        extends JpaRepository<Intervention, Long> {

    List<Intervention> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<Intervention> findByFacultyIdOrderByCreatedAtDesc(Long facultyId);

    List<Intervention> findByFacultyIdAndStudentIdOrderByCreatedAtDesc(
            Long facultyId, Long studentId);
}
