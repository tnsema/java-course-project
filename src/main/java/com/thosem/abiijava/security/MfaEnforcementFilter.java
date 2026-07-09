package com.thosem.abiijava.security;

import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.security.MfaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class MfaEnforcementFilter extends OncePerRequestFilter {
    private final UserRepository users;
    private final MfaService mfa;

    public MfaEnforcementFilter(UserRepository users, MfaService mfa) {
        this.users = users;
        this.mfa = mfa;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            chain.doFilter(request, response);
            return;
        }
        var user = users.findByEmail(authentication.getName()).orElse(null);
        if (user == null) {
            chain.doFilter(request, response);
            return;
        }
        boolean enabled = mfa.isEnabled(user);
        boolean verified = Boolean.TRUE.equals(request.getSession().getAttribute(MfaAuthenticationState.VERIFIED));
        if (enabled && !verified) {
            request.getSession().invalidate();
            SecurityContextHolder.clearContext();
            response.sendRedirect(request.getContextPath() + "/login?mfaRequired");
            return;
        }
        if (!enabled && mfa.isMandatory(user) && !isEnrollmentRoute(request.getRequestURI())) {
            response.sendRedirect(request.getContextPath() + "/settings?tab=security&mfaRequired");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isEnrollmentRoute(String uri) {
        return uri.equals("/settings")
                || uri.startsWith("/settings/mfa/")
                || uri.equals("/logout")
                || uri.startsWith("/css/")
                || uri.startsWith("/js/")
                || uri.startsWith("/images/");
    }
}
