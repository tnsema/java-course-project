package com.thosem.abiijava.controller.auth;

import com.thosem.abiijava.service.account.AccountNavigationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    private final AccountNavigationService accountNavigationService;

    public LoginController(AccountNavigationService accountNavigationService) {
        this.accountNavigationService = accountNavigationService;
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            return "redirect:" + accountNavigationService.dashboardUrl(authentication);
        }
        return "auth/login";
    }
}
