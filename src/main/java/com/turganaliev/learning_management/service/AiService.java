package com.turganaliev.learning_management.service;

import com.turganaliev.learning_management.logging.LogMarkers;
import com.turganaliev.learning_management.model.ChatMessage;
import com.turganaliev.learning_management.model.SenderType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private static final String RATE_LIMITED_REPLY =
            "Rate limit reached. Please wait a few seconds before asking again.";
    private static final String UNAVAILABLE_REPLY =
            "The assistant is temporarily unavailable. Please try again shortly.";

    @Value("${ai.api.key:default-key}")
    private String apiKey;

    private final RestTemplate restTemplate;

    public AiService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Sends the conversation to Gemini.
     *
     * @param systemContext page material the answer should be grounded in, or
     *                      null to ask without any. It travels as the request's
     *                      system instruction rather than being glued onto the
     *                      question, so what gets stored as the user's message
     *                      stays exactly what they typed.
     */
    public String explainWithHistory(List<ChatMessage> history, String newMessage, String systemContext) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + apiKey;

        List<Map<String, Object>> contents = new ArrayList<>();

        for (ChatMessage msg : history) {
            String role = msg.getSender() == SenderType.USER ? "user" : "model";
            contents.add(Map.of(
                    "role", role,
                    "parts", List.of(Map.of("text", msg.getContent()))
            ));
        }

        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", newMessage))
        ));

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", contents);
        if (systemContext != null) {
            requestBody.put("system_instruction",
                    Map.of("parts", List.of(Map.of("text", systemContext))));
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        long startedAt = System.currentTimeMillis();

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            String text = extractText(response.getBody());

            log.info("Gemini answered in {} ms ({} turns of history, {} chars of context)",
                    System.currentTimeMillis() - startedAt,
                    history.size(),
                    systemContext == null ? 0 : systemContext.length());
            return text;

        } catch (HttpClientErrorException.TooManyRequests e) {
            log.warn("Gemini rate limit hit after {} ms; returning a holding message",
                    System.currentTimeMillis() - startedAt);
            return RATE_LIMITED_REPLY;

        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
            // A bad or missing key takes the assistant out entirely, not just
            // this one request, so it is worth waking someone up for.
            log.error(LogMarkers.CRITICAL,
                    "Gemini rejected our API key ({}). The assistant is down until the key is fixed.",
                    e.getStatusCode());
            return UNAVAILABLE_REPLY;

        } catch (RestClientException e) {
            log.error("Gemini call failed after {} ms: {}",
                    System.currentTimeMillis() - startedAt, e.getMessage());
            return UNAVAILABLE_REPLY;

        } catch (RuntimeException e) {
            // A response shaped differently from what extractText expects.
            log.error("Could not read Gemini's response: {}", e.getMessage());
            return UNAVAILABLE_REPLY;
        }
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<String, Object> body) {
        List<Map<String, Object>> candidates =
                (List<Map<String, Object>>) body.get("candidates");
        Map<String, Object> content =
                (Map<String, Object>) candidates.get(0).get("content");
        List<Map<String, Object>> parts =
                (List<Map<String, Object>>) content.get("parts");
        return (String) parts.get(0).get("text");
    }
}
