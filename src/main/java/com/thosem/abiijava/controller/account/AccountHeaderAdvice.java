package com.thosem.abiijava.controller.account;

import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.account.AccountNavigationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class AccountHeaderAdvice {
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final AccountNavigationService accountNavigationService;

    public AccountHeaderAdvice(UserRepository users, ProfileRepository profiles, AccountNavigationService accountNavigationService) {
        this.users = users;
        this.profiles = profiles;
        this.accountNavigationService = accountNavigationService;
    }

    @ModelAttribute("headerDisplayName")
    public String headerDisplayName(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "";
        }
        return users.findByEmail(authentication.getName())
                .flatMap(profiles::findByUser)
                .map(profile -> profile.getFirstName() + " " + profile.getLastName())
                .orElse("ABII user");
    }

    @ModelAttribute("headerDashboardUrl")
    public String dashboardUrl(Authentication authentication) {
        return accountNavigationService.dashboardUrl(authentication);
    }

    @ModelAttribute("headerProfilePicture")
    public String profilePicture(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }
        return users.findByEmail(authentication.getName())
                .flatMap(profiles::findByUser)
                .map(profile -> profile.getProfilePicture())
                .filter(path -> path != null && !path.isBlank())
                .orElse(null);
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
