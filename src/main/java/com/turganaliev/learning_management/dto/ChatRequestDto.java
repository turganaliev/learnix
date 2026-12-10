package com.turganaliev.learning_management.dto;

import com.turganaliev.learning_management.model.ContextType;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatRequestDto {
    @NotBlank(message = "Message cannot be blank")
    private String message;
    private Long chatSessionId;
    private Long sectionId;
    private ContextType contextType;
}
