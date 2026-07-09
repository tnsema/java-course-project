package com.thosem.abiijava.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

@Component
public class AbsoluteSessionLifetimeFilter extends OncePerRequestFilter {
    private final Duration maximumLifetime;

    public AbsoluteSessionLifetimeFilter(
            @Value("${app.security.session.absolute-hours:12}") long maximumHours) {
        this.maximumLifetime = Duration.ofHours(maximumHours);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            Instant createdAt = Instant.ofEpochMilli(session.getCreationTime());
            if (createdAt.plus(maximumLifetime).isBefore(Instant.now())) {
                session.invalidate();
                response.sendRedirect(request.getContextPath() + "/login?expired");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
