package com.thosem.abiijava.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.account.AccountNavigationService;
import com.thosem.abiijava.service.security.MfaService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

@Component
public class RoleBasedAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final AccountLoginService accountLoginService;
    private final UserRepository userRepository;
    private final MfaService mfaService;
    private final AccountNavigationService accountNavigationService;
    private final long challengeSeconds;

    public RoleBasedAuthenticationSuccessHandler(AccountLoginService accountLoginService,
                                                  UserRepository userRepository,
                                                  MfaService mfaService,
                                                  AccountNavigationService accountNavigationService,
                                                  @Value("${app.security.mfa.challenge-minutes:5}") long challengeMinutes) {
        this.accountLoginService = accountLoginService;
        this.userRepository = userRepository;
        this.mfaService = mfaService;
        this.accountNavigationService = accountNavigationService;
        this.challengeSeconds = challengeMinutes * 60;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {
        String target = accountNavigationService.dashboardUrl(authentication);
        var user = userRepository.findByEmail(authentication.getName()).orElseThrow();
        if (mfaService.isEnabled(user)) {
            var session = request.getSession();
            session.setAttribute(MfaAuthenticationState.PENDING_EMAIL, authentication.getName());
            session.setAttribute(MfaAuthenticationState.PENDING_EXPIRES,
                    Instant.now().plusSeconds(challengeSeconds).toString());
            session.setAttribute(MfaAuthenticationState.PENDING_TARGET, target);
            session.setAttribute(MfaAuthenticationState.PENDING_ATTEMPTS, 0);
            SecurityContextHolder.clearContext();
            session.removeAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            response.sendRedirect("/mfa/challenge");
            return;
        }
        request.getSession().setAttribute(MfaAuthenticationState.VERIFIED, true);
        accountLoginService.recordSuccess(authentication.getName(), request.getRemoteAddr());
        if (mfaService.isMandatory(user)) {
            response.sendRedirect("/settings?tab=security&mfaRequired");
            return;
        }
        response.sendRedirect(target);
    }

}
