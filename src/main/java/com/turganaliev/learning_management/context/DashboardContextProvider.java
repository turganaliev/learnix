package com.turganaliev.learning_management.context;

import com.turganaliev.learning_management.model.ContextType;
import com.turganaliev.learning_management.model.Course;
import com.turganaliev.learning_management.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DashboardContextProvider implements ContextProvider {

    @Override
    public ContextType getType() {
        return ContextType.DASHBOARD;
    }

    @Override
    public String buildContext(User user, Long targetId) {
        List<Course> courses = user.getEnrolledCourses();

        String courseList = (courses == null || courses.isEmpty())
                ? "The student is not enrolled in any courses yet."
                : courses.stream()
                .map(c -> "- %s: %s".formatted(c.getTitle(), c.getDescription()))
                .collect(Collectors.joining("\n"));

        return """
                You are a learning assistant on the student's home page.
                Help them decide what to study and answer questions about their courses.
                Keep answers short and use Markdown.

                --- ENROLLED COURSES ---
                %s
                """.formatted(courseList);
    }
}