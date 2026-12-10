package com.turganaliev.learning_management.context;

import com.turganaliev.learning_management.exception.SectionNotFoundException;
import com.turganaliev.learning_management.model.ContextType;
import com.turganaliev.learning_management.model.Section;
import com.turganaliev.learning_management.model.User;
import com.turganaliev.learning_management.repository.SectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SectionContextProvider implements ContextProvider {
    private final SectionRepository sectionRepository;

    @Override
    public ContextType getType() {
        return ContextType.SECTION;
    }

    @Override
    public String buildContext(User user, Long targetId) {
        Section section = sectionRepository.findById(targetId)
                .orElseThrow(() -> new SectionNotFoundException("Section not found!"));

        return """
                You are a learning assistant embedded in a lesson page.
                The student is currently reading the lesson below.
                Answer their questions using this material as the primary source.
                If the answer is not in the material, say so, then answer briefly from general knowledge.
                Keep answers short and use Markdown.

                --- LESSON MATERIAL ---
                %s
                """.formatted(section.getContent());
    }
}