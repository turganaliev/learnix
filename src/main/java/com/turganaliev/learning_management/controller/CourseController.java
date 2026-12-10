package com.turganaliev.learning_management.controller;

import com.turganaliev.learning_management.dto.CourseRequestDto;
import com.turganaliev.learning_management.dto.CourseResponseDto;
import com.turganaliev.learning_management.dto.SectionRequestDto;
import com.turganaliev.learning_management.dto.SectionResponseDto;
import com.turganaliev.learning_management.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    /** Only these roles may author course material. */
    private static final String AUTHORS_ONLY = "hasAnyRole('TEACHER', 'ADMIN')";

    private final CourseService courseService;

    // ----------------------------------------------------------------- reading

    @GetMapping
    public ResponseEntity<List<CourseResponseDto>> courses() {
        return ResponseEntity.ok(courseService.getAllCourses());
    }

    /** Declared before "/{courseId}" so the literal path wins the match. */
    @GetMapping("/enrolled")
    public ResponseEntity<List<CourseResponseDto>> enrolledCourses() {
        return ResponseEntity.ok(courseService.getEnrolledCourses());
    }

    @GetMapping("/{courseId}")
    public ResponseEntity<CourseResponseDto> course(@PathVariable Long courseId) {
        return ResponseEntity.ok(courseService.getCourse(courseId));
    }

    @GetMapping("/{courseId}/sections")
    public ResponseEntity<List<SectionResponseDto>> sections(@PathVariable Long courseId) {
        return ResponseEntity.ok(courseService.getCourseSections(courseId));
    }

    // --------------------------------------------------------------- authoring

    @PostMapping
    @PreAuthorize(AUTHORS_ONLY)
    public ResponseEntity<CourseResponseDto> createCourse(@Valid @RequestBody CourseRequestDto request) {
        return ResponseEntity.status(201).body(courseService.createCourse(request));
    }

    @PutMapping("/{courseId}")
    @PreAuthorize(AUTHORS_ONLY)
    public ResponseEntity<CourseResponseDto> updateCourse(@PathVariable Long courseId,
                                                          @Valid @RequestBody CourseRequestDto request) {
        return ResponseEntity.ok(courseService.updateCourse(courseId, request));
    }

    @DeleteMapping("/{courseId}")
    @PreAuthorize(AUTHORS_ONLY)
    public ResponseEntity<Void> deleteCourse(@PathVariable Long courseId) {
        courseService.deleteCourse(courseId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{courseId}/sections")
    @PreAuthorize(AUTHORS_ONLY)
    public ResponseEntity<SectionResponseDto> createSection(@PathVariable Long courseId,
                                                            @Valid @RequestBody SectionRequestDto request) {
        return ResponseEntity.status(201).body(courseService.createSection(courseId, request));
    }

    @PutMapping("/{courseId}/sections/{sectionId}")
    @PreAuthorize(AUTHORS_ONLY)
    public ResponseEntity<SectionResponseDto> updateSection(@PathVariable Long courseId,
                                                            @PathVariable Long sectionId,
                                                            @Valid @RequestBody SectionRequestDto request) {
        return ResponseEntity.ok(courseService.updateSection(courseId, sectionId, request));
    }

    @DeleteMapping("/{courseId}/sections/{sectionId}")
    @PreAuthorize(AUTHORS_ONLY)
    public ResponseEntity<Void> deleteSection(@PathVariable Long courseId,
                                              @PathVariable Long sectionId) {
        courseService.deleteSection(courseId, sectionId);
        return ResponseEntity.noContent().build();
    }

    // --------------------------------------------------------------- enrolment

    @PostMapping("/{courseId}/enrollment")
    public ResponseEntity<Void> enroll(@PathVariable Long courseId) {
        courseService.enroll(courseId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{courseId}/enrollment")
    public ResponseEntity<Void> unenroll(@PathVariable Long courseId) {
        courseService.unenroll(courseId);
        return ResponseEntity.noContent().build();
    }
}
