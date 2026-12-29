package com.trekverse.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.Semester;

@Repository
public interface SemesterRepository
        extends JpaRepository<Semester, Long> {

    List<Semester> findBySemesterNumber(Integer semesterNumber);

    List<Semester> findByAcademicYear(String academicYear);

    boolean existsBySemesterNumberAndAcademicYear(
            Integer semesterNumber,
            String academicYear
    );

    boolean existsBySemesterNumberAndAcademicYearAndSemesterIdNot(
            Integer semesterNumber,
            String academicYear,
            Long semesterId
    );
}