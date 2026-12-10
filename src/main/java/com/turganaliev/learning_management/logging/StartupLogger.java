package com.turganaliev.learning_management.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Announces, once, that the application is actually serving traffic.
 *
 * <p>Spring Boot's own banner appears before the context has finished starting,
 * so this listens for {@link ApplicationReadyEvent} instead: when this line is
 * in the log, the API is genuinely accepting requests.</p>
 */
@Component
public class StartupLogger {

    private static final Logger log = LoggerFactory.getLogger(StartupLogger.class);

    private final Environment environment;

    @Value("${server.port:8080}")
    private String port;

    public StartupLogger(Environment environment) {
        this.environment = environment;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        String[] profiles = environment.getActiveProfiles();

        log.info("Server started listening on port {} (profiles: {})",
                port, profiles.length == 0 ? "default" : String.join(", ", profiles));

        if (!environment.containsProperty("ai.api.key")) {
            log.warn("No ai.api.key is configured; the assistant will not be able to answer");
        }
    }
}
