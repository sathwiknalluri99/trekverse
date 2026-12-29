
package com.trekverse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.Marks;
import com.trekverse.service.MarksService;

@RestController
@RequestMapping("/api/marks")
public class MarksController {

    private final MarksService marksService;

    public MarksController(MarksService marksService) {
        this.marksService = marksService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Marks addMarks(@RequestBody Marks marks) {
        return marksService.saveMarks(marks);
    }

    @GetMapping
    public List<Marks> getAllMarks() {
        return marksService.getAllMarks();
    }

    @GetMapping("/{id}")
    public Marks getMarksById(@PathVariable Long id) {
        return marksService.getMarksById(id);
    }

    @GetMapping("/enrollment/{enrollmentId}")
    public List<Marks> getMarksByEnrollment(
            @PathVariable Long enrollmentId) {
        return marksService.getMarksByEnrollment(enrollmentId);
    }

    @PutMapping("/{id}")
    public Marks updateMarks(
            @PathVariable Long id,
            @RequestBody Marks marks) {
        return marksService.updateMarks(id, marks);
    }

    @DeleteMapping("/{id}")
    public String deleteMarks(@PathVariable Long id) {
        marksService.deleteMarks(id);
        return "Marks deleted successfully";
    }
}
