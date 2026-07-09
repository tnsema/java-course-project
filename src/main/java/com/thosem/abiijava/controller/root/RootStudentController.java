package com.thosem.abiijava.controller.root;

import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.enums.AccountStatus;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.auth.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class RootStudentController {

    private final ProfileRepository profileRepository;
    private final UserRepository userRepository;

    public RootStudentController(ProfileRepository profileRepository, UserRepository userRepository) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/root/students")
    public String students(Model model) {
        List<Profile> studentProfiles = profileRepository.findByUserRolesNameOrderByCreatedAtDesc("STUDENT");
        model.addAttribute("studentProfiles", studentProfiles);
        model.addAttribute("totalStudents", studentProfiles.size());
        model.addAttribute("activeStudents", studentProfiles.stream()
                .filter(profile -> profile.getUser().getAccountStatus() == AccountStatus.ACTIVE)
                .count());
        model.addAttribute("pendingStudents", studentProfiles.stream()
                .filter(profile -> profile.getUser().getAccountStatus() == AccountStatus.PENDING_VERIFICATION)
                .count());
        model.addAttribute("lockedStudents", studentProfiles.stream()
                .filter(profile -> profile.getUser().getAccountStatus() == AccountStatus.LOCKED)
                .count());
        model.addAttribute("allUsers", userRepository.count());
        return "root/students";
    }
}
