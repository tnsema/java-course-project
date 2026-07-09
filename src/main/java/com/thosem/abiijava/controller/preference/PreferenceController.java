package com.thosem.abiijava.controller.preference;

import com.thosem.abiijava.constant.LanguageCode;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.PreferredCommunicationChannel;
import com.thosem.abiijava.enums.ThemeMode;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.preference.UserPreferenceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

@Controller
public class PreferenceController {

    private final UserPreferenceService userPreferenceService;
    private final UserRepository userRepository;
    private final LocaleResolver localeResolver;

    public PreferenceController(
            UserPreferenceService userPreferenceService,
            UserRepository userRepository,
            LocaleResolver localeResolver
    ) {
        this.userPreferenceService = userPreferenceService;
        this.userRepository = userRepository;
        this.localeResolver = localeResolver;
    }

    @PostMapping("/preferences/language")
    public String updateLanguage(
            @RequestParam String languageCode,
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        userPreferenceService.updateLanguage(currentUser(authentication), languageCode);
        localeResolver.setLocale(request, response, Locale.forLanguageTag(languageCode));
        return redirectBack(request);
    }

    @PostMapping("/preferences/theme")
    public String updateTheme(
            @RequestParam ThemeMode themeMode,
            Authentication authentication,
            HttpServletRequest request
    ) {
        userPreferenceService.updateTheme(currentUser(authentication), themeMode);
        return redirectBack(request);
    }

    @PostMapping("/preferences/communication-channel")
    public String updateCommunicationChannel(
            @RequestParam PreferredCommunicationChannel communicationChannel,
            Authentication authentication,
            HttpServletRequest request
    ) {
        userPreferenceService.updateCommunicationChannel(currentUser(authentication), communicationChannel);
        return redirectBack(request);
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    private String redirectBack(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null) {
            return "redirect:/";
        }
        try {
            java.net.URI uri = java.net.URI.create(referer);
            String host = request.getServerName();
            if (uri.isAbsolute() && !host.equalsIgnoreCase(uri.getHost())) {
                return "redirect:/";
            }
            String path = uri.getRawPath();
            if (path == null || !path.startsWith("/") || path.startsWith("//")) {
                return "redirect:/";
            }
            String query = uri.getRawQuery();
            return "redirect:" + path + (query == null ? "" : "?" + query);
        } catch (IllegalArgumentException ex) {
            return "redirect:/";
        }
    }
}
