package com.thosem.abiijava.controller.account;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.preference.UserPreferenceRepository;
import com.thosem.abiijava.service.account.ProfilePictureService;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import com.thosem.abiijava.service.security.MfaService;

import java.util.Map;

@Controller
public class AccountPageController {
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final MfaService mfaService;
    private final ProfilePictureService profilePictureService;

    public AccountPageController(
            UserRepository userRepository,
            ProfileRepository profileRepository,
            UserPreferenceRepository preferenceRepository,
            MfaService mfaService,
            ProfilePictureService profilePictureService
    ) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.preferenceRepository = preferenceRepository;
        this.mfaService = mfaService;
        this.profilePictureService = profilePictureService;
    }

    @GetMapping("/profile")
    public String profile(Authentication authentication, Model model) {
        User user = currentUser(authentication);
        model.addAttribute("user", user);
        model.addAttribute("profile", profileRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found.")));
        return "account/profile";
    }

    @PostMapping("/profile/picture")
    @ResponseBody
    public ResponseEntity<Map<String, String>> uploadProfilePicture(Authentication authentication, MultipartFile profilePicture) {
        try {
            String url = profilePictureService.upload(currentUser(authentication), profilePicture);
            return ResponseEntity.ok(Map.of("url", url));
        } catch (BadRequestException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/settings")
    public String settings(Authentication authentication, Model model) {
        User user = currentUser(authentication);
        model.addAttribute("user", user);
        model.addAttribute("profile", profileRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found.")));
        model.addAttribute("preferences", preferenceRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Preferences not found.")));
        model.addAttribute("mfaEnabled", mfaService.isEnabled(user));
        model.addAttribute("mfaMandatory", mfaService.isMandatory(user));
        model.addAttribute("remainingRecoveryCodes", mfaService.remainingRecoveryCodes(user));
        return "account/settings";
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }
}
