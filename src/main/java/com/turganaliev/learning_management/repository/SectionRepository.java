package com.turganaliev.learning_management.repository;

import com.turganaliev.learning_management.model.Course;
import com.turganaliev.learning_management.model.Section;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SectionRepository extends JpaRepository<Section, Long> {
    List<Section> findByCourseOrderByOrderIndexAsc(Course course);
    Optional<Section> findByCourseAndTitle(Course course, String title);
    long countByCourse(Course course);
}
