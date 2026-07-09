package com.thosem.abiijava.controller.auth;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.security.AccountLoginService;
import com.thosem.abiijava.security.DatabaseUserDetailsService;
import com.thosem.abiijava.security.MfaAuthenticationState;
import com.thosem.abiijava.service.security.MfaService;
import com.thosem.abiijava.service.security.QrCodeService;
import com.thosem.abiijava.service.security.SecurityAuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.Duration;
import java.time.Instant;

@Controller
public class MfaController {
    private final UserRepository users;
    private final MfaService mfa;
    private final QrCodeService qrCodes;
    private final DatabaseUserDetailsService userDetailsService;
    private final AccountLoginService accountLoginService;
    private final SecurityAuditService audit;
    private final HttpSessionSecurityContextRepository contextRepository =
            new HttpSessionSecurityContextRepository();

    public MfaController(UserRepository users, MfaService mfa, QrCodeService qrCodes,
                         DatabaseUserDetailsService userDetailsService,
                         AccountLoginService accountLoginService, SecurityAuditService audit) {
        this.users = users;
        this.mfa = mfa;
        this.qrCodes = qrCodes;
        this.userDetailsService = userDetailsService;
        this.accountLoginService = accountLoginService;
        this.audit = audit;
    }

    @GetMapping("/mfa/challenge")
    public String challenge(HttpSession session, Model model) {
        if (!pendingChallengeIsValid(session)) return "redirect:/login?mfaExpired";
        model.addAttribute("email", maskedEmail((String) session.getAttribute(MfaAuthenticationState.PENDING_EMAIL)));
        return "auth/mfa-challenge";
    }

    @PostMapping("/mfa/challenge")
    public String verifyChallenge(@RequestParam String code, HttpServletRequest request,
                                  HttpServletResponse response, Model model) {
        HttpSession session = request.getSession(false);
        if (session == null || !pendingChallengeIsValid(session)) return "redirect:/login?mfaExpired";
        String email = (String) session.getAttribute(MfaAuthenticationState.PENDING_EMAIL);
        User user = users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        int attempts = (Integer) session.getAttribute(MfaAuthenticationState.PENDING_ATTEMPTS) + 1;
        session.setAttribute(MfaAuthenticationState.PENDING_ATTEMPTS, attempts);
        if (attempts > 5) {
            audit.failure("MFA_LOGIN", user.getPublicId(), "Challenge attempt limit exceeded");
            session.invalidate();
            return "redirect:/login?mfaLocked";
        }
        MfaService.VerifyResult result = mfa.verify(user, code);
        if (result == MfaService.VerifyResult.INVALID || result == MfaService.VerifyResult.REPLAYED) {
            audit.failure("MFA_LOGIN", user.getPublicId(),
                    result == MfaService.VerifyResult.REPLAYED ? "Replayed code rejected" : "Invalid code");
            model.addAttribute("email", maskedEmail(email));
            model.addAttribute("error", result == MfaService.VerifyResult.REPLAYED
                    ? "That code has already been used. Wait for a new code."
                    : "The code was not accepted. Try the current code or a recovery code.");
            return "auth/mfa-challenge";
        }
        String target = (String) session.getAttribute(MfaAuthenticationState.PENDING_TARGET);
        clearPending(session);
        session.setAttribute(MfaAuthenticationState.VERIFIED, true);
        var principal = userDetailsService.loadUserByUsername(email);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities());
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        request.changeSessionId();
        contextRepository.saveContext(context, request, response);
        accountLoginService.recordSuccess(email, request.getRemoteAddr());
        audit.success("MFA_LOGIN", user.getPublicId(),
                result == MfaService.VerifyResult.RECOVERY_CODE ? "Recovery code used" : "TOTP accepted");
        return "redirect:" + (target == null ? "/" : target);
    }

    @GetMapping("/settings/mfa/setup")
    public String setup(Authentication authentication, HttpSession session, Model model) {
        User user = currentUser(authentication);
        if (mfa.isEnabled(user)) return "redirect:/settings?tab=security";
        String secret = (String) session.getAttribute(MfaAuthenticationState.ENROLLMENT_SECRET);
        Instant started = parseInstant(session.getAttribute(MfaAuthenticationState.ENROLLMENT_STARTED));
        if (secret == null || started == null || Duration.between(started, Instant.now()).toMinutes() >= 10) {
            secret = mfa.newSecret();
            session.setAttribute(MfaAuthenticationState.ENROLLMENT_SECRET, secret);
            session.setAttribute(MfaAuthenticationState.ENROLLMENT_STARTED, Instant.now().toString());
        }
        model.addAttribute("secret", secret);
        model.addAttribute("qrCode", qrCodes.asDataUri(mfa.provisioningUri(user, secret)));
        return "account/mfa-setup";
    }

    @PostMapping("/settings/mfa/setup")
    public String enable(Authentication authentication, HttpSession session,
                         @RequestParam String code, Model model,
                         RedirectAttributes redirectAttributes) {
        User user = currentUser(authentication);
        String secret = (String) session.getAttribute(MfaAuthenticationState.ENROLLMENT_SECRET);
        Instant started = parseInstant(session.getAttribute(MfaAuthenticationState.ENROLLMENT_STARTED));
        if (secret == null || started == null || Duration.between(started, Instant.now()).toMinutes() >= 10) {
            return "redirect:/settings/mfa/setup?expired";
        }
        try {
            var recoveryCodes = mfa.enable(user, secret, code);
            session.removeAttribute(MfaAuthenticationState.ENROLLMENT_SECRET);
            session.removeAttribute(MfaAuthenticationState.ENROLLMENT_STARTED);
            session.setAttribute(MfaAuthenticationState.VERIFIED, true);
            redirectAttributes.addFlashAttribute("recoveryCodes", recoveryCodes);
            redirectAttributes.addFlashAttribute("success",
                    "Two-factor authentication is now protecting your account.");
            return "redirect:/settings?tab=security";
        } catch (BadRequestException exception) {
            model.addAttribute("secret", secret);
            model.addAttribute("qrCode", qrCodes.asDataUri(mfa.provisioningUri(user, secret)));
            model.addAttribute("error", exception.getMessage());
            return "account/mfa-setup";
        }
    }

    @PostMapping("/settings/mfa/recovery-codes")
    public String regenerate(Authentication authentication, @RequestParam String code,
                             RedirectAttributes redirectAttributes) {
        try {
            redirectAttributes.addFlashAttribute("recoveryCodes",
                    mfa.regenerateRecoveryCodes(currentUser(authentication), code));
            redirectAttributes.addFlashAttribute("success", "New recovery codes generated. Previous codes no longer work.");
        } catch (BadRequestException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/settings?tab=security";
    }

    @PostMapping("/settings/mfa/disable")
    public String disable(Authentication authentication, @RequestParam String currentPassword,
                          @RequestParam String code, HttpSession session,
                          RedirectAttributes redirectAttributes) {
        try {
            mfa.disable(currentUser(authentication), currentPassword, code);
            session.removeAttribute(MfaAuthenticationState.VERIFIED);
            redirectAttributes.addFlashAttribute("success", "Two-factor authentication has been disabled.");
        } catch (BadRequestException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/settings?tab=security";
    }

    private User currentUser(Authentication authentication) {
        return users.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    private boolean pendingChallengeIsValid(HttpSession session) {
        String email = (String) session.getAttribute(MfaAuthenticationState.PENDING_EMAIL);
        Instant expires = parseInstant(session.getAttribute(MfaAuthenticationState.PENDING_EXPIRES));
        return email != null && expires != null && expires.isAfter(Instant.now());
    }

    private Instant parseInstant(Object value) {
        try { return value == null ? null : Instant.parse(value.toString()); }
        catch (Exception ignored) { return null; }
    }

    private void clearPending(HttpSession session) {
        session.removeAttribute(MfaAuthenticationState.PENDING_EMAIL);
        session.removeAttribute(MfaAuthenticationState.PENDING_EXPIRES);
        session.removeAttribute(MfaAuthenticationState.PENDING_TARGET);
        session.removeAttribute(MfaAuthenticationState.PENDING_ATTEMPTS);
    }

    private String maskedEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) return "***" + email.substring(Math.max(at, 0));
        return email.charAt(0) + "***" + email.substring(at);
    }
}
