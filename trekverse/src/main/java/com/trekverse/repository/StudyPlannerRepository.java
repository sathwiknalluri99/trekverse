
package com.trekverse.repository;

import com.trekverse.entity.StudyPlanner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudyPlannerRepository
        extends JpaRepository<StudyPlanner, Long> {

    List<StudyPlanner> findByStudentId(Long studentId);

    List<StudyPlanner> findByStudentIdAndStatus(
            Long studentId, String status);

    List<StudyPlanner> findByStudentIdOrderByPlannedDateAsc(
            Long studentId);

    Optional<StudyPlanner> findByPlanIdAndStudentId(
            Long planId, Long studentId);
}
