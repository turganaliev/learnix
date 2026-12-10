package com.turganaliev.learning_management.controller;

import com.turganaliev.learning_management.exception.*;
import com.turganaliev.learning_management.logging.LogMarkers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(
            MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage())
        );
        log.debug("Rejected a request that failed validation: {}", errors);
        return ResponseEntity.badRequest().body(errors);
    }

    @ExceptionHandler(UserNameAlreadyExistsException.class)
    public ResponseEntity<String> handleUsernameExists(UserNameAlreadyExistsException ex) {
        log.info("Registration refused: {}", ex.getMessage());
        return ResponseEntity.status(409).body(ex.getMessage());
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<String> handleEmailExists(EmailAlreadyExistsException ex) {
        log.info("Registration refused: {}", ex.getMessage());
        return ResponseEntity.status(409).body(ex.getMessage());
    }

    /**
     * A unique constraint the service layer did not anticipate. Reporting it as
     * a conflict is both more accurate and more useful than a blanket 500, and
     * the detail stays in the log rather than going out to the caller.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Database rejected the write: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(409).body("That conflicts with something already saved");
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<String> handleUserNotFound(UserNotFoundException ex) {
        log.warn("User not found: {}", ex.getMessage());
        return ResponseEntity.status(404).body(ex.getMessage());
    }

    @ExceptionHandler(ChatSessionNotFoundException.class)
    public ResponseEntity<String> handleChatSessionNotFound(ChatSessionNotFoundException ex) {
        log.warn("Chat session not found: {}", ex.getMessage());
        return ResponseEntity.status(404).body(ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedAccessException.class)
    public ResponseEntity<String> handleUnauthorizedAccessException(UnauthorizedAccessException ex) {
        log.warn("Blocked an attempt to reach another user's data: {}", ex.getMessage());
        return ResponseEntity.status(403).body(ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<String> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Blocked a call the caller's role does not allow: {}", ex.getMessage());
        return ResponseEntity.status(403).body("You do not have permission to perform this action");
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<String> handleInvalidPassword(InvalidPasswordException ex) {
        log.info("Failed login attempt");
        return ResponseEntity.status(401).body(ex.getMessage());
    }

    @ExceptionHandler(CourseNotFoundException.class)
    public ResponseEntity<String> handleCourseNotFound(CourseNotFoundException ex) {
        log.warn("Course not found: {}", ex.getMessage());
        return ResponseEntity.status(404).body(ex.getMessage());
    }

    @ExceptionHandler(SectionNotFoundException.class)
    public ResponseEntity<String> handleSectionNotFound(SectionNotFoundException ex) {
        log.warn("Section not found: {}", ex.getMessage());
        return ResponseEntity.status(404).body(ex.getMessage());
    }

    /**
     * Last resort. Anything reaching here is a bug rather than a bad request,
     * so it is logged with its stack trace and the caller is told nothing that
     * would describe our internals.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleUnexpected(Exception ex) throws Exception {
        if (ex instanceof ErrorResponse) {
            // Spring raises these for an unknown path, a wrong HTTP method, an
            // unreadable body and so on. They already carry the right status,
            // and turning them into 500s here would be a lie.
            throw ex;
        }

        log.error(LogMarkers.CRITICAL, "Unhandled exception, responding 500", ex);
        return ResponseEntity.status(500).body("Something went wrong on our side");
    }
}
