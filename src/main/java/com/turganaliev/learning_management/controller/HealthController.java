package com.turganaliev.learning_management.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Says the API is up, without needing a token.
 *
 * <p>On a free hosting tier the server is shut down after a spell of inactivity
 * and takes the better part of a minute to come back. The sign-in page calls
 * this as soon as it loads, so the wait happens while the visitor is reading
 * the page rather than after they press a button.</p>
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    @GetMapping
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "ok"));
    }
}
