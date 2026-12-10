package com.turganaliev.learning_management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CourseRequestDto {

    @NotBlank(message = "Title cannot be blank")
    @Size(max = 200, message = "Title cannot be longer than 200 characters")
    private String title;

    @Size(max = 2000, message = "Description cannot be longer than 2000 characters")
    private String description;
}
