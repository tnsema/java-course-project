package com.thosem.abiijava.service.account;

import com.thosem.abiijava.entity.auth.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AccountNavigationService {

    public String dashboardUrl(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "/";
        }
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        return dashboardUrl(authorities);
    }

    public String dashboardUrl(User user) {
        Set<String> authorities = user.getRoles().stream()
                .map(role -> "ROLE_" + role.getName())
                .collect(Collectors.toSet());
        return dashboardUrl(authorities);
    }

    private String dashboardUrl(Set<String> authorities) {
        if (authorities.contains("PASSWORD_CHANGE_REQUIRED")) {
            return "/password/initial-change";
        }
        if (!authorities.contains("ACCOUNT_ACTIVE") && authorities.stream().anyMatch(authority -> authority.startsWith("ROLE_"))) {
            return "/verify/email";
        }
        if (authorities.contains("ROLE_ROOT")) return "/root/dashboard";
        if (authorities.contains("ROLE_ADMIN")) return "/admin/dashboard";
        if (authorities.contains("ROLE_INSTRUCTOR")) return "/instructor/dashboard";
        if (authorities.contains("ROLE_STUDENT")) return "/student/dashboard";
        return "/";
    }
}
