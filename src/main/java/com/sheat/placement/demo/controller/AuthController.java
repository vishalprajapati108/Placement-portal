package com.sheat.placement.demo.controller;

import com.sheat.placement.demo.dto.RegisterRequest;
import com.sheat.placement.demo.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String showRegistrationForm(
            @ModelAttribute("registerRequest") RegisterRequest registerRequest) {
        return "register";
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("registerRequest") RegisterRequest registerRequest,
            BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "register";
        }

        if (!authService.register(registerRequest)) {
            bindingResult.rejectValue("email", "duplicate", "An account with this email already exists.");
            return "register";
        }

        return "redirect:/login?registered";
    }
}
