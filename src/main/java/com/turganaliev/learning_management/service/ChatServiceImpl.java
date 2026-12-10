package com.turganaliev.learning_management.service;

import com.turganaliev.learning_management.context.ContextProvider;
import com.turganaliev.learning_management.dto.ChatMessageResponseDto;
import com.turganaliev.learning_management.dto.ChatResponseDto;
import com.turganaliev.learning_management.dto.ChatSessionResponseDto;
import com.turganaliev.learning_management.exception.ChatSessionNotFoundException;
import com.turganaliev.learning_management.exception.SectionNotFoundException;
import com.turganaliev.learning_management.exception.UnauthorizedAccessException;
import com.turganaliev.learning_management.exception.UserNotFoundException;
import com.turganaliev.learning_management.model.*;
import com.turganaliev.learning_management.repository.ChatMessageRepository;
import com.turganaliev.learning_management.repository.ChatSessionRepository;
import com.turganaliev.learning_management.repository.SectionRepository;
import com.turganaliev.learning_management.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatServiceImpl.class);

    /**
     * How many past messages travel with a question. The whole lesson already
     * goes along as context, so an unbounded history would make every request
     * slower and more expensive than the last one.
     */
    private static final int MAX_HISTORY_MESSAGES = 20;

    private static final int MAX_TITLE_LENGTH = 50;

    private final AiService aiService;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final SectionRepository sectionRepository;

    /** Every context source Spring found; turned into a lookup by type below. */
    private final List<ContextProvider> contextProviders;
    private Map<ContextType, ContextProvider> providerMap;

    @PostConstruct
    void initProviders() {
        providerMap = contextProviders.stream()
                .collect(Collectors.toMap(ContextProvider::getType, provider -> provider));
        log.info("Chat context providers registered: {}", providerMap.keySet());
    }

    @Override
    @Transactional
    public ChatResponseDto chat(String message, Long sessionId, Long sectionId, ContextType contextType) {
        User user = getCurrentUser();

        ChatSession chatSession;
        String systemContext = null;

        if (sectionId != null) {
            // A question asked from a lesson page. The section identifies the
            // conversation on its own, so the client never has to track a session id.
            Section section = requireSection(sectionId);
            systemContext = buildContext(ContextType.SECTION, user, sectionId);
            chatSession = findOrCreateSectionSession(user, section);
        } else {
            chatSession = (sessionId != null)
                    ? requireOwnedSession(user, sessionId)
                    : createGeneralSession(user, message);

            if (contextType == ContextType.DASHBOARD) {
                systemContext = buildContext(ContextType.DASHBOARD, user, null);
            }
        }

        List<ChatMessage> history = recentHistory(chatSession);

        saveMessage(chatSession, message, SenderType.USER);

        log.debug("Asking the model for {} (session {}, {} messages of history, {} chars of context)",
                user.getUsername(), chatSession.getId(), history.size(),
                systemContext == null ? 0 : systemContext.length());

        String aiResponseText = aiService.explainWithHistory(history, message, systemContext);

        saveMessage(chatSession, aiResponseText, SenderType.AI);

        return new ChatResponseDto(aiResponseText, chatSession.getId());
    }

    @Override
    public List<ChatSessionResponseDto> getUserSessions() {
        User user = getCurrentUser();

        // Section conversations live on their lesson pages, so the general
        // sidebar deliberately leaves them out.
        return chatSessionRepository.findByUserAndSectionIsNullOrderByCreatedAtDesc(user).stream()
                .map(session -> new ChatSessionResponseDto(
                        session.getId(), session.getTitle(), session.getCreatedAt()))
                .collect(Collectors.toList());
    }

    @Override
    public List<ChatMessageResponseDto> getSessionMessages(Long sessionId) {
        User user = getCurrentUser();
        ChatSession chatSession = requireOwnedSession(user, sessionId);

        return toDtos(chatMessageRepository.findByChatSessionOrderByTimestampAsc(chatSession));
    }

    @Override
    public List<ChatMessageResponseDto> getSectionMessages(Long sectionId) {
        User user = getCurrentUser();
        Section section = requireSection(sectionId);

        // No session yet simply means the student has not asked anything here,
        // which is an empty history rather than an error.
        return chatSessionRepository.findByUserAndSection(user, section)
                .map(session -> toDtos(
                        chatMessageRepository.findByChatSessionOrderByTimestampAsc(session)))
                .orElseGet(List::of);
    }

    @Override
    @Transactional
    public void clearSectionChat(Long sectionId) {
        User user = getCurrentUser();
        Section section = requireSection(sectionId);

        chatSessionRepository.findByUserAndSection(user, section).ifPresent(session -> {
            // Messages are mapped with cascade + orphanRemoval, so removing the
            // session removes the whole conversation with it.
            chatSessionRepository.delete(session);
            log.info("User {} cleared the chat on section {}", user.getUsername(), sectionId);
        });
    }

    // ----------------------------------------------------------------- helpers

    private String buildContext(ContextType type, User user, Long targetId) {
        ContextProvider provider = providerMap.get(type);

        if (provider == null) {
            log.warn("No context provider registered for {}; asking the model without context", type);
            return null;
        }
        return provider.buildContext(user, targetId);
    }

    private ChatSession findOrCreateSectionSession(User user, Section section) {
        return chatSessionRepository.findByUserAndSection(user, section)
                .orElseGet(() -> {
                    ChatSession newSession = new ChatSession();
                    newSession.setTitle(section.getTitle());
                    newSession.setCreatedAt(LocalDateTime.now());
                    newSession.setUser(user);
                    newSession.setSection(section);

                    ChatSession saved = chatSessionRepository.save(newSession);
                    log.info("Opened chat session {} for user {} on section {}",
                            saved.getId(), user.getUsername(), section.getId());
                    return saved;
                });
    }

    private ChatSession createGeneralSession(User user, String firstMessage) {
        ChatSession newSession = new ChatSession();
        newSession.setTitle(firstMessage.substring(0, Math.min(firstMessage.length(), MAX_TITLE_LENGTH)));
        newSession.setCreatedAt(LocalDateTime.now());
        newSession.setUser(user);

        ChatSession saved = chatSessionRepository.save(newSession);
        log.info("Opened general chat session {} for user {}", saved.getId(), user.getUsername());
        return saved;
    }

    private ChatSession requireOwnedSession(User user, Long sessionId) {
        ChatSession chatSession = chatSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ChatSessionNotFoundException("Chat session not found!"));

        if (!chatSession.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedAccessException("You do not have access to this chat session");
        }
        return chatSession;
    }

    private Section requireSection(Long sectionId) {
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> new SectionNotFoundException("Section not found!"));
    }

    /** The tail of the conversation, oldest first, capped so prompts stay a sane size. */
    private List<ChatMessage> recentHistory(ChatSession chatSession) {
        List<ChatMessage> all = chatMessageRepository.findByChatSessionOrderByTimestampAsc(chatSession);

        if (all.size() <= MAX_HISTORY_MESSAGES) {
            return all;
        }
        return all.subList(all.size() - MAX_HISTORY_MESSAGES, all.size());
    }

    private void saveMessage(ChatSession chatSession, String content, SenderType sender) {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setContent(content);
        chatMessage.setTimestamp(LocalDateTime.now());
        chatMessage.setSender(sender);
        chatMessage.setChatSession(chatSession);
        chatMessageRepository.save(chatMessage);
    }

    private List<ChatMessageResponseDto> toDtos(List<ChatMessage> messages) {
        return messages.stream()
                .map(msg -> new ChatMessageResponseDto(
                        msg.getContent(), msg.getSender(), msg.getTimestamp()))
                .collect(Collectors.toList());
    }

    private User getCurrentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found!"));
    }
}
