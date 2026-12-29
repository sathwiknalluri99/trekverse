package com.trekverse.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.Marks;

@Repository
public interface MarksRepository extends JpaRepository<Marks, Long> {

    List<Marks> findByEnrollmentId(Long enrollmentId);
}