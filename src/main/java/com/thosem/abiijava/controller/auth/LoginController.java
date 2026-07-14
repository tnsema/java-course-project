package com.thosem.abiijava.controller.auth;

import com.thosem.abiijava.service.account.AccountNavigationService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    private final AccountNavigationService accountNavigationService;
    private final ObjectProvider<ClientRegistrationRepository> clientRegistrationRepository;

    public LoginController(AccountNavigationService accountNavigationService,
                           ObjectProvider<ClientRegistrationRepository> clientRegistrationRepository) {
        this.accountNavigationService = accountNavigationService;
        this.clientRegistrationRepository = clientRegistrationRepository;
    }

    @GetMapping("/login")
    public String login(Authentication authentication, Model model) {
        if (authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            return "redirect:" + accountNavigationService.dashboardUrl(authentication);
        }
        model.addAttribute("googleOAuthEnabled", googleOAuthEnabled());
        return "auth/login";
    }

    private boolean googleOAuthEnabled() {
        ClientRegistrationRepository repository = clientRegistrationRepository.getIfAvailable();
        return repository != null && repository.findByRegistrationId("google") != null;
    }
}
