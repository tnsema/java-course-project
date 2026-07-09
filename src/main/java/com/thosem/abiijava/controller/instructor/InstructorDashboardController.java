package com.thosem.abiijava.controller.instructor;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InstructorDashboardController {

    @GetMapping("/instructor/dashboard")
    public String dashboard() {
        return "instructor/dashboard";
    }
}
