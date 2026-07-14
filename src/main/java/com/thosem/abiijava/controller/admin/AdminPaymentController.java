package com.thosem.abiijava.controller.admin;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.payment.PaymentService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/admin/payments")
public class AdminPaymentController {
    private final PaymentService payments;
    private final UserRepository users;

    public AdminPaymentController(PaymentService payments, UserRepository users) {
        this.payments = payments;
        this.users = users;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("payments", payments.awaitingManualVerification());
        return "admin/payments/list";
    }

    @GetMapping("/{publicId}")
    public String view(@PathVariable UUID publicId, Model model) {
        model.addAttribute("payment", payments.payment(publicId));
        return "admin/payments/view";
    }

    @PostMapping("/{publicId}/verify")
    public String verify(Authentication authentication, @PathVariable UUID publicId, @RequestParam(required = false) String notes, RedirectAttributes redirectAttributes) {
        try {
            payments.verifyManual(publicId, currentUser(authentication), notes);
            redirectAttributes.addFlashAttribute("success", "Payment verified and enrollment activated.");
            return "redirect:/admin/payments";
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/admin/payments/" + publicId;
        }
    }

    @PostMapping("/{publicId}/reject")
    public String reject(Authentication authentication, @PathVariable UUID publicId, @RequestParam(required = false) String notes, RedirectAttributes redirectAttributes) {
        try {
            payments.rejectManual(publicId, currentUser(authentication), notes);
            redirectAttributes.addFlashAttribute("success", "Payment proof rejected.");
            return "redirect:/admin/payments";
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/admin/payments/" + publicId;
        }
    }

    private User currentUser(Authentication authentication) {
        return users.findByEmail(authentication.getName()).orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }
}
