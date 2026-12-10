package com.turganaliev.learning_management.service;

import com.turganaliev.learning_management.dto.CourseRequestDto;
import com.turganaliev.learning_management.dto.CourseResponseDto;
import com.turganaliev.learning_management.dto.SectionRequestDto;
import com.turganaliev.learning_management.dto.SectionResponseDto;
import com.turganaliev.learning_management.exception.CourseNotFoundException;
import com.turganaliev.learning_management.exception.SectionNotFoundException;
import com.turganaliev.learning_management.exception.UserNotFoundException;
import com.turganaliev.learning_management.model.ChatSession;
import com.turganaliev.learning_management.model.Course;
import com.turganaliev.learning_management.model.Section;
import com.turganaliev.learning_management.model.User;
import com.turganaliev.learning_management.repository.ChatSessionRepository;
import com.turganaliev.learning_management.repository.CourseRepository;
import com.turganaliev.learning_management.repository.SectionRepository;
import com.turganaliev.learning_management.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private static final Logger log = LoggerFactory.getLogger(CourseServiceImpl.class);

    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final UserRepository userRepository;
    private final ChatSessionRepository chatSessionRepository;

    // ----------------------------------------------------------------- reading

    @Override
    public List<CourseResponseDto> getAllCourses() {
        return courseRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseResponseDto> getEnrolledCourses() {
        User user = getCurrentUser();
        List<Course> enrolled = user.getEnrolledCourses();

        if (enrolled == null) {
            return List.of();
        }
        return enrolled.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public CourseResponseDto getCourse(Long courseId) {
        return toDto(requireCourse(courseId));
    }

    @Override
    public List<SectionResponseDto> getCourseSections(Long courseId) {
        Course course = requireCourse(courseId);

        return sectionRepository.findByCourseOrderByOrderIndexAsc(course).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    // --------------------------------------------------------------- authoring

    @Override
    @Transactional
    public CourseResponseDto createCourse(CourseRequestDto request) {
        Course course = new Course();
        course.setTitle(request.getTitle());
        course.setDescription(request.getDescription());

        Course saved = courseRepository.save(course);
        log.info("User {} created course {} ('{}')",
                currentUsername(), saved.getId(), saved.getTitle());
        return toDto(saved);
    }

    @Override
    @Transactional
    public CourseResponseDto updateCourse(Long courseId, CourseRequestDto request) {
        Course course = requireCourse(courseId);
        course.setTitle(request.getTitle());
        course.setDescription(request.getDescription());

        Course saved = courseRepository.save(course);
        log.info("User {} updated course {}", currentUsername(), courseId);
        return toDto(saved);
    }

    @Override
    @Transactional
    public void deleteCourse(Long courseId) {
        Course course = requireCourse(courseId);

        // Chat sessions point at sections, and the sections go when the course
        // does. Clear the conversations first or the delete hits a foreign key.
        List<Section> sections = sectionRepository.findByCourseOrderByOrderIndexAsc(course);
        if (!sections.isEmpty()) {
            List<ChatSession> sessions = chatSessionRepository.findBySectionIn(sections);
            if (!sessions.isEmpty()) {
                chatSessionRepository.deleteAll(sessions);
                log.info("Removed {} chat session(s) belonging to course {}", sessions.size(), courseId);
            }
        }

        // Students keep a reference to the course through the join table, so the
        // link has to go before the course itself can be removed.
        List<User> enrolledUsers = course.getEnrolledUsers();
        if (enrolledUsers != null) {
            for (User student : enrolledUsers) {
                if (student.getEnrolledCourses() != null) {
                    student.getEnrolledCourses().removeIf(c -> c.getId().equals(courseId));
                    userRepository.save(student);
                }
            }
        }

        courseRepository.delete(course);
        log.info("User {} deleted course {} ('{}')",
                currentUsername(), courseId, course.getTitle());
    }

    @Override
    @Transactional
    public SectionResponseDto createSection(Long courseId, SectionRequestDto request) {
        Course course = requireCourse(courseId);

        Section section = new Section();
        section.setCourse(course);
        section.setTitle(request.getTitle());
        section.setContent(request.getContent());
        section.setOrderIndex(request.getOrderIndex() != null
                ? request.getOrderIndex()
                : nextOrderIndex(course));

        Section saved = sectionRepository.save(section);
        log.info("User {} added section {} ('{}') to course {}",
                currentUsername(), saved.getId(), saved.getTitle(), courseId);
        return toDto(saved);
    }

    @Override
    @Transactional
    public SectionResponseDto updateSection(Long courseId, Long sectionId, SectionRequestDto request) {
        Section section = requireSectionOfCourse(courseId, sectionId);

        section.setTitle(request.getTitle());
        section.setContent(request.getContent());
        if (request.getOrderIndex() != null) {
            section.setOrderIndex(request.getOrderIndex());
        }

        Section saved = sectionRepository.save(section);
        log.info("User {} updated section {} of course {}", currentUsername(), sectionId, courseId);
        return toDto(saved);
    }

    @Override
    @Transactional
    public void deleteSection(Long courseId, Long sectionId) {
        Section section = requireSectionOfCourse(courseId, sectionId);

        List<ChatSession> sessions = chatSessionRepository.findBySection(section);
        if (!sessions.isEmpty()) {
            chatSessionRepository.deleteAll(sessions);
            log.info("Removed {} chat session(s) belonging to section {}", sessions.size(), sectionId);
        }

        sectionRepository.delete(section);
        log.info("User {} deleted section {} of course {}", currentUsername(), sectionId, courseId);
    }

    // --------------------------------------------------------------- enrolment

    @Override
    @Transactional
    public void enroll(Long courseId) {
        User user = getCurrentUser();
        Course course = requireCourse(courseId);

        if (user.getEnrolledCourses() == null) {
            user.setEnrolledCourses(new ArrayList<>());
        }

        boolean already = user.getEnrolledCourses().stream()
                .anyMatch(c -> c.getId().equals(courseId));

        if (already) {
            log.debug("User {} is already enrolled in course {}", user.getUsername(), courseId);
            return;
        }

        user.getEnrolledCourses().add(course);
        userRepository.save(user);
        log.info("User {} enrolled in course {} ('{}')",
                user.getUsername(), courseId, course.getTitle());
    }

    @Override
    @Transactional
    public void unenroll(Long courseId) {
        User user = getCurrentUser();
        requireCourse(courseId);

        if (user.getEnrolledCourses() == null) {
            return;
        }

        boolean removed = user.getEnrolledCourses().removeIf(c -> c.getId().equals(courseId));
        if (removed) {
            userRepository.save(user);
            log.info("User {} left course {}", user.getUsername(), courseId);
        }
    }

    // ----------------------------------------------------------------- helpers

    private Course requireCourse(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException("Course not found!"));
    }

    /**
     * Loads a section and checks it really belongs to the course in the URL, so
     * a mismatched pair is a 404 rather than an edit applied to the wrong course.
     */
    private Section requireSectionOfCourse(Long courseId, Long sectionId) {
        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new SectionNotFoundException("Section not found!"));

        if (section.getCourse() == null || !section.getCourse().getId().equals(courseId)) {
            throw new SectionNotFoundException("Section not found in this course!");
        }
        return section;
    }

    private int nextOrderIndex(Course course) {
        return sectionRepository.findByCourseOrderByOrderIndexAsc(course).stream()
                .map(Section::getOrderIndex)
                .filter(java.util.Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0) + 1;
    }

    private User getCurrentUser() {
        return userRepository.findByUsername(currentUsername())
                .orElseThrow(() -> new UserNotFoundException("User not found!"));
    }

    private String currentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private CourseResponseDto toDto(Course course) {
        return new CourseResponseDto(course.getId(), course.getTitle(), course.getDescription());
    }

    private SectionResponseDto toDto(Section section) {
        return new SectionResponseDto(
                section.getId(), section.getTitle(), section.getContent(), section.getOrderIndex());
    }
}
