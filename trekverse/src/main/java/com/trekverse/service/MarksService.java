
package com.trekverse.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

import com.trekverse.entity.Marks;
import com.trekverse.repository.MarksRepository;

@Service
public class MarksService {

    private final MarksRepository marksRepository;

    public MarksService(MarksRepository marksRepository) {
        this.marksRepository = marksRepository;
    }

    public Marks saveMarks(Marks marks) {

        if (marks.getMarksObtained().compareTo(BigDecimal.ZERO) < 0
                || marks.getMaximumMarks().compareTo(BigDecimal.ZERO) <= 0
                || marks.getMarksObtained().compareTo(marks.getMaximumMarks()) > 0) {
            throw new RuntimeException("Invalid marks values");
        }

        return marksRepository.save(marks);
    }

    public List<Marks> getAllMarks() {
        return marksRepository.findAll();
    }

    public Marks getMarksById(Long id) {
        return marksRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Marks record not found: " + id));
    }

    public List<Marks> getMarksByEnrollment(Long enrollmentId) {
        return marksRepository.findByEnrollmentId(enrollmentId);
    }

    public Marks updateMarks(Long id, Marks updatedMarks) {

        Marks existing = getMarksById(id);

        if (updatedMarks.getMarksObtained().compareTo(BigDecimal.ZERO) < 0
                || updatedMarks.getMaximumMarks().compareTo(BigDecimal.ZERO) <= 0
                || updatedMarks.getMarksObtained().compareTo(updatedMarks.getMaximumMarks()) > 0) {
            throw new RuntimeException("Invalid marks values");
        }

        existing.setEnrollmentId(updatedMarks.getEnrollmentId());
        existing.setAssessmentName(updatedMarks.getAssessmentName());
        existing.setMarksObtained(updatedMarks.getMarksObtained());
        existing.setMaximumMarks(updatedMarks.getMaximumMarks());
        existing.setAssessmentDate(updatedMarks.getAssessmentDate());

        return marksRepository.save(existing);
    }

    public void deleteMarks(Long id) {
        Marks marks = getMarksById(id);
        marksRepository.delete(marks);
    }
}
