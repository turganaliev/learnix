package com.turganaliev.learning_management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SectionRequestDto {

    @NotBlank(message = "Title cannot be blank")
    @Size(max = 200, message = "Title cannot be longer than 200 characters")
    private String title;

    /** Markdown written by the teacher; rendered on the client, never on the server. */
    @NotBlank(message = "Content cannot be blank")
    private String content;

    /** Where the section sits in the course. Left empty, it goes to the end. */
    @PositiveOrZero(message = "Order index cannot be negative")
    private Integer orderIndex;
}
