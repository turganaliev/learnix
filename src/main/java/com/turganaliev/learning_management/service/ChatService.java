package com.turganaliev.learning_management.service;

import com.turganaliev.learning_management.dto.ChatMessageResponseDto;
import com.turganaliev.learning_management.dto.ChatResponseDto;
import com.turganaliev.learning_management.dto.ChatSessionResponseDto;
import com.turganaliev.learning_management.model.ContextType;

import java.util.List;

public interface ChatService {
    ChatResponseDto chat(String message, Long sessionId, Long sectionId, ContextType contextType);
    List<ChatSessionResponseDto> getUserSessions();
    List<ChatMessageResponseDto> getSessionMessages(Long sessionId);
    List<ChatMessageResponseDto> getSectionMessages(Long sectionId);

    /** Throws away the conversation held against this section so the next question starts fresh. */
    void clearSectionChat(Long sectionId);
}
