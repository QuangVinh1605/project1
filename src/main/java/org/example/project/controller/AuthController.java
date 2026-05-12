package org.example.project.controller;

import org.example.project.dto.RegisterRequest;
import org.example.project.repository.UserProfileRepository;
import org.example.project.repository.UsersRepository;
import org.example.project.service.AuthService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

@Controller
public class AuthController {

    private final AuthService authService;
    private final UsersRepository usersRepository;
    private final UserProfileRepository userProfileRepository;

    public AuthController(AuthService authService,
                          UsersRepository usersRepository,
                          UserProfileRepository userProfileRepository) {
        this.authService = authService;
        this.usersRepository = usersRepository;
        this.userProfileRepository = userProfileRepository;
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("form", new RegisterRequest());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterRequest request,
                           BindingResult bindingResult,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            if (usersRepository.existsByUsername(request.getUsername())) {
                bindingResult.rejectValue("username", "error.username", "Username already exists");
            }
            if (userProfileRepository.existsByEmail(request.getEmail())) {
                bindingResult.rejectValue("email", "error.email", "Email already exists");
            }
            if (userProfileRepository.existsByPhone(request.getPhone())) {
                bindingResult.rejectValue("phone", "error.phone", "Phone number already exists");
            }
        }

        if (bindingResult.hasErrors()) {
            return "register";
        }

        try {
            authService.register(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created successfully! Please log in.");
            return "redirect:/login";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("form", request);
            return "register";
        }
    }
}
