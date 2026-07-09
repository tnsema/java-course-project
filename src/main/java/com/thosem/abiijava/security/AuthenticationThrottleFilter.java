package com.thosem.abiijava.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

@Component
public class AuthenticationThrottleFilter extends OncePerRequestFilter {

    private static final Map<String, Integer> LIMITS = Map.of(
            "/login", 20,
            "/register", 5,
            "/become-instructor", 5,
            "/account-setup", 10,
            "/forgot-password", 5,
            "/reset-password", 10,
            "/verify/email/send", 5,
            "/verify/phone/send", 5
    );

    private final RequestThrottleService throttleService;

    public AuthenticationThrottleFilter(RequestThrottleService throttleService) {
        this.throttleService = throttleService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Integer limit = "POST".equals(request.getMethod()) ? LIMITS.get(request.getRequestURI()) : null;
        if (limit != null) {
            String client = request.getRemoteAddr();
            if (!throttleService.allow(request.getRequestURI() + ":" + client, limit, Duration.ofMinutes(1))) {
                response.sendError(HttpStatus.TOO_MANY_REQUESTS.value(), "Too many requests. Please try again later.");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
