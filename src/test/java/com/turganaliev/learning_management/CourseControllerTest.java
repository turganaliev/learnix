package com.turganaliev.learning_management;

import com.turganaliev.learning_management.controller.CourseController;
import com.turganaliev.learning_management.dto.CourseRequestDto;
import com.turganaliev.learning_management.dto.CourseResponseDto;
import com.turganaliev.learning_management.repository.UserRepository;
import com.turganaliev.learning_management.service.CourseService;
import com.turganaliev.learning_management.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers who is allowed to author course material.
 *
 * <p>The production {@code SecurityConfig} is a plain {@code @Configuration} and
 * so is not part of a {@code @WebMvcTest} slice. Method security is switched on
 * explicitly below, otherwise {@code @PreAuthorize} would silently do nothing
 * here and the test would pass for the wrong reason.</p>
 */
@WebMvcTest(CourseController.class)
class CourseControllerTest {

    @TestConfiguration
    @EnableMethodSecurity
    static class MethodSecurityTestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    @WithMockUser(roles = "STUDENT")
    void listCourses_AnySignedInUser_Succeeds() throws Exception {
        when(courseService.getAllCourses())
                .thenReturn(List.of(new CourseResponseDto(1L, "Java Fundamentals", "Core Java")));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Java Fundamentals"));
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void createCourse_AsTeacher_Created() throws Exception {
        CourseRequestDto request = new CourseRequestDto();
        request.setTitle("Discrete Mathematics");
        request.setDescription("Sets, logic and functions");

        when(courseService.createCourse(any()))
                .thenReturn(new CourseResponseDto(7L, "Discrete Mathematics", "Sets, logic and functions"));

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void createCourse_AsStudent_Forbidden() throws Exception {
        CourseRequestDto request = new CourseRequestDto();
        request.setTitle("Discrete Mathematics");

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        verify(courseService, never()).createCourse(any());
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void createCourse_BlankTitle_BadRequest() throws Exception {
        CourseRequestDto request = new CourseRequestDto();
        request.setTitle("");

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(courseService, never()).createCourse(any());
    }
}
