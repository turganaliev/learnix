package com.turganaliev.learning_management.service;

import com.turganaliev.learning_management.dto.CourseRequestDto;
import com.turganaliev.learning_management.dto.CourseResponseDto;
import com.turganaliev.learning_management.dto.SectionRequestDto;
import com.turganaliev.learning_management.dto.SectionResponseDto;

import java.util.List;

public interface CourseService {

    // Reading — open to any signed-in user
    List<CourseResponseDto> getAllCourses();
    List<CourseResponseDto> getEnrolledCourses();
    CourseResponseDto getCourse(Long courseId);
    List<SectionResponseDto> getCourseSections(Long courseId);

    // Authoring — teachers and admins only (enforced in the controller)
    CourseResponseDto createCourse(CourseRequestDto request);
    CourseResponseDto updateCourse(Long courseId, CourseRequestDto request);
    void deleteCourse(Long courseId);

    SectionResponseDto createSection(Long courseId, SectionRequestDto request);
    SectionResponseDto updateSection(Long courseId, Long sectionId, SectionRequestDto request);
    void deleteSection(Long courseId, Long sectionId);

    // Enrolment — acts on the signed-in user
    void enroll(Long courseId);
    void unenroll(Long courseId);
}
