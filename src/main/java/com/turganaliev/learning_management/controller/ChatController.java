package com.turganaliev.learning_management.controller;

import com.turganaliev.learning_management.dto.ChatMessageResponseDto;
import com.turganaliev.learning_management.dto.ChatRequestDto;
import com.turganaliev.learning_management.dto.ChatResponseDto;
import com.turganaliev.learning_management.dto.ChatSessionResponseDto;
import com.turganaliev.learning_management.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/request")
    public ResponseEntity<ChatResponseDto> request(@Valid @RequestBody ChatRequestDto message) {
        ChatResponseDto response = chatService.chat(
                message.getMessage(), message.getChatSessionId(),
                message.getSectionId(), message.getContextType());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<ChatSessionResponseDto>> sessions() {
        return ResponseEntity.ok(chatService.getUserSessions());
    }

    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<List<ChatMessageResponseDto>> messages(@PathVariable Long sessionId) {
        return ResponseEntity.ok(chatService.getSessionMessages(sessionId));
    }

    @GetMapping("/sections/{sectionId}/messages")
    public ResponseEntity<List<ChatMessageResponseDto>> sectionMessages(@PathVariable Long sectionId) {
        return ResponseEntity.ok(chatService.getSectionMessages(sectionId));
    }

    /** Clears this section's conversation; the next question opens a new one. */
    @DeleteMapping("/sections/{sectionId}/messages")
    public ResponseEntity<Void> clearSectionChat(@PathVariable Long sectionId) {
        chatService.clearSectionChat(sectionId);
        return ResponseEntity.noContent().build();
    }
}
