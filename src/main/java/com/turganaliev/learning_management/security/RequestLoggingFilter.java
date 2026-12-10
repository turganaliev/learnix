package com.turganaliev.learning_management.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Writes one line per API call: who called what, and how it ended.
 *
 * <p>Runs after {@link JwtAuthenticationFilter} so the caller's name is already
 * known. The request line is DEBUG because it is noise in production and gold
 * while debugging; the outcome is logged at a level that matches the status, so
 * a failing endpoint shows up without turning DEBUG on.</p>
 */
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String caller = currentUsername();
        String endpoint = request.getMethod() + " " + request.getRequestURI();
        long startedAt = System.currentTimeMillis();

        log.debug("User {} called {}", caller, endpoint);

        try {
            filterChain.doFilter(request, response);
        } finally {
            long tookMs = System.currentTimeMillis() - startedAt;
            int status = response.getStatus();

            if (status >= 500) {
                log.error("{} returned {} for user {} after {} ms", endpoint, status, caller, tookMs);
            } else if (status >= 400) {
                log.warn("{} returned {} for user {} after {} ms", endpoint, status, caller, tookMs);
            } else {
                log.debug("{} returned {} for user {} after {} ms", endpoint, status, caller, tookMs);
            }
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Only API traffic is interesting; static assets and the H2 console are not.
        return !request.getRequestURI().startsWith("/api/");
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (authentication == null) ? "anonymous" : authentication.getName();
    }
}
