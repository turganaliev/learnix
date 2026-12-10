package com.turganaliev.learning_management.logging;

import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

/**
 * SLF4J has five levels — TRACE, DEBUG, INFO, WARN, ERROR — and no CRITICAL.
 *
 * <p>Rather than invent a sixth level, the few conditions that mean "the service
 * cannot do its job at all" are logged at ERROR with this marker attached. A log
 * aggregator can then filter or alert on the marker, which is what a separate
 * CRITICAL level would have been used for anyway.</p>
 */
public final class LogMarkers {

    /** The application is unable to serve a core feature, not just one request. */
    public static final Marker CRITICAL = MarkerFactory.getMarker("CRITICAL");

    private LogMarkers() {
    }
}
