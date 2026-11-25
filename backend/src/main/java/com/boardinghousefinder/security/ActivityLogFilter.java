package com.boardinghousefinder.security;

import com.boardinghousefinder.service.ActivityService;
import com.boardinghousefinder.service.impl.ActivityLabels;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * After a successful change request (POST/PUT/PATCH/DELETE) by a signed-in user, records what they did so
 * administrators can see it. Reads (GET) are not logged, and neither are presence pings or sign-up calls.
 * (Not a @Component on purpose: SecurityConfig adds it to the security chain exactly once.)
 */
public class ActivityLogFilter extends OncePerRequestFilter {

    private static final Set<String> LOGGED_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final ActivityService activityService;

    public ActivityLogFilter(ActivityService activityService) {
        this.activityService = activityService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !LOGGED_METHODS.contains(request.getMethod())
                || path.startsWith("/api/presence") || path.startsWith("/api/auth") || path.startsWith("/api/dev");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        AuthenticatedUser user = auth != null && auth.getPrincipal() instanceof AuthenticatedUser u ? u : null;
        chain.doFilter(request, response);
        if (user != null && response.getStatus() < 400) {
            activityService.record(user, ActivityLabels.label(request.getMethod(), request.getRequestURI()));
        }
    }
}
