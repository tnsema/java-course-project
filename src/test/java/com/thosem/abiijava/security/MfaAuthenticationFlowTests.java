package com.thosem.abiijava.security;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.account.AccountNavigationService;
import com.thosem.abiijava.service.security.MfaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MfaAuthenticationFlowTests {
    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void firstFactorDoesNotLeaveAnAuthenticatedSessionWhenMfaIsEnabled() throws Exception {
        AccountLoginService loginService = mock(AccountLoginService.class);
        UserRepository users = mock(UserRepository.class);
        MfaService mfa = mock(MfaService.class);
        User user = new User("secured@example.com", null, "hash");
        when(users.findByEmail("secured@example.com")).thenReturn(Optional.of(user));
        when(mfa.isEnabled(user)).thenReturn(true);
        var handler = new RoleBasedAuthenticationSuccessHandler(loginService, users, mfa, new AccountNavigationService(), 5);
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "secured@example.com", null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"),
                        new SimpleGrantedAuthority("ACCOUNT_ACTIVE")));
        request.getSession().setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, "first-factor-context");
        SecurityContextHolder.getContext().setAuthentication(authentication);

        handler.onAuthenticationSuccess(request, response, authentication);

        assertEquals("/mfa/challenge", response.getRedirectedUrl());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNull(request.getSession().getAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
        assertEquals("secured@example.com",
                request.getSession().getAttribute(MfaAuthenticationState.PENDING_EMAIL));
        verifyNoInteractions(loginService);
    }
}
