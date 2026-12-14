package com.alumni.portal.web;

import com.alumni.portal.model.*;
import com.alumni.portal.repo.UserRepository;
import com.alumni.portal.service.CurrentUser;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final CurrentUser current;

    public AccountController(UserRepository users, PasswordEncoder encoder, CurrentUser current) {
        this.users = users;
        this.encoder = encoder;
        this.current = current;
    }

    @GetMapping("/")
    String home() { return "index"; }

    @GetMapping("/login")
    String login() { return "login"; }

    @GetMapping("/register")
    String registerForm() { return "register"; }

    @PostMapping("/register")
    String register(@Valid @ModelAttribute("form") Forms.Register form, BindingResult result,
                    Model model, RedirectAttributes flash) {
        // Nobody can sign themselves up as an admin. BCrypt reads at most 72 bytes.
        if (result.hasErrors() || form.role() == Role.ADMIN
                || form.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            model.addAttribute("error",
                "Check your details. The password needs 10 to 72 characters and the email must be valid.");
            return "register";
        }
        String email = form.email().trim().toLowerCase(Locale.ROOT);
        String hash = encoder.encode(form.password());
        // Same message whether or not the email is taken, so accounts cannot be discovered.
        if (!users.existsByEmail(email)) {
            User user = new User(form.name().trim(), email, hash, form.role(), Status.PENDING);
            user.setSkills(form.skills());
            try {
                users.save(user);
            } catch (DataIntegrityViolationException alreadyRegistered) {
                // two submissions at once: the first one wins
            }
        }
        flash.addFlashAttribute("message", "Registration received. You can sign in once an admin approves it.");
        return "redirect:/login";
    }

    @GetMapping("/profile")
    String profile() { return "profile"; }

    @PostMapping("/profile")
    String saveProfile(@Valid @ModelAttribute("form") Forms.Profile form, BindingResult result,
                       Principal principal, RedirectAttributes flash) {
        if (result.hasErrors()) {
            flash.addFlashAttribute("error", "Not saved. Check field lengths, and start links with https://");
            return "redirect:/profile";
        }
        User me = current.of(principal);
        me.setName(form.name().trim());
        me.setHeadline(form.headline());
        me.setCompany(form.company());
        me.setLocation(form.location());
        me.setSkills(form.skills());
        me.setLinkedin(form.linkedin());
        me.setBio(form.bio());
        me.setMentorAvailable(me.getRole() == Role.ALUMNI && form.mentorAvailable());
        users.save(me);
        flash.addFlashAttribute("message", "Profile saved.");
        return "redirect:/profile";
    }
}
