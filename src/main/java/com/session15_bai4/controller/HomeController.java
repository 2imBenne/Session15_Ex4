package com.session15_bai4.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping("/user/home")
    public String userHome(Authentication authentication) {
        return "Welcome, " + authentication.getName() + "! Roles: " + authentication.getAuthorities();
    }

    @GetMapping("/librarian/dashboard")
    public String librarianDashboard(Authentication authentication) {
        return "Librarian Dashboard - " + authentication.getName();
    }

    @GetMapping("/admin/panel")
    public String adminPanel(Authentication authentication) {
        return "Admin Panel - " + authentication.getName();
    }
}
