package com.thosem.abiijava.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class RoleBasedAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {
        response.sendRedirect(resolveTargetUrl(authentication));
    }

    private String resolveTargetUrl(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.equals("ROLE_ROOT")
                        || authority.equals("ROLE_ADMIN")
                        || authority.equals("ROLE_INSTRUCTOR")
                        || authority.equals("ROLE_STUDENT"))
                .findFirst()
                .map(authority -> switch (authority) {
                    case "ROLE_ROOT" -> "/root/dashboard";
                    case "ROLE_ADMIN" -> "/admin/dashboard";
                    case "ROLE_INSTRUCTOR" -> "/instructor/dashboard";
                    default -> "/student/dashboard";
                })
                .orElse("/student/dashboard");
    }
}
