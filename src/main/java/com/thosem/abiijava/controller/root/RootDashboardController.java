package com.thosem.abiijava.controller.root;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class RootDashboardController {

    @GetMapping("/root/dashboard")
    public String dashboard() {
        return "root/dashboard";
    }
}
