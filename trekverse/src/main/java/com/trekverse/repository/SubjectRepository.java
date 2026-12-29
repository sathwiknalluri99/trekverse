package com.trekverse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.Subject;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {

    boolean existsBySubjectCode(String subjectCode);

    boolean existsBySubjectCodeAndSubjectIdNot(
            String subjectCode,
            Long subjectId
    );
}