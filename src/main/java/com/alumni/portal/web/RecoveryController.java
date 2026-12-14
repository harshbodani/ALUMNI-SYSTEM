package com.alumni.portal.web;

import com.alumni.portal.model.*;
import com.alumni.portal.repo.UserRepository;
import com.alumni.portal.service.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Email confirmation, forgotten passwords and account deletion. */
@Controller
public class RecoveryController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Tokens tokens;
    private final AccountEmails emails;
    private final RateLimiter limiter;
    private final AccountDeletion deletion;
    private final CurrentUser current;

    public RecoveryController(UserRepository users, PasswordEncoder encoder, Tokens tokens, AccountEmails emails,
                              RateLimiter limiter, AccountDeletion deletion, CurrentUser current) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
        this.emails = emails;
        this.limiter = limiter;
        this.deletion = deletion;
        this.current = current;
    }

    // Opening a link only shows a button: mail scanners follow links, and must not use them up.
    @GetMapping("/verify")
    String verifyPage(@RequestParam String token, Model model) {
        model.addAttribute("token", token);
        return "verify";
    }

    @PostMapping("/verify")
    String verify(@RequestParam String token, RedirectAttributes flash) {
        var owner = tokens.consume(token, TokenPurpose.VERIFY_EMAIL).flatMap(users::findById);
        if (owner.isEmpty()) {
            flash.addFlashAttribute("error", "That link has expired or was already used. Ask for a new one.");
            return "redirect:/verify/resend";
        }
        User user = owner.get();
        user.setEmailVerified(true);
        users.save(user);
        flash.addFlashAttribute("message", "Email confirmed. You can sign in once your account is approved.");
        return "redirect:/login";
    }

    @GetMapping("/verify/resend")
    String resendPage() { return "resend"; }

    @PostMapping("/verify/resend")
    String resend(@RequestParam String email, HttpServletRequest request, RedirectAttributes flash) {
        if (limiter.allowIp(request.getRemoteAddr())) {
            users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(u -> !u.isEmailVerified() && u.getStatus() != Status.REJECTED)
                .ifPresent(emails::verification);
        }
        flash.addFlashAttribute("message", "If that account needs confirming, a new link is on its way.");
        return "redirect:/login";
    }

    @GetMapping("/forgot")
    String forgotPage() { return "forgot"; }

    @PostMapping("/forgot")
    String forgot(@RequestParam String email, HttpServletRequest request, RedirectAttributes flash) {
        if (limiter.allowIp(request.getRemoteAddr())) {
            users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(u -> u.getStatus() != Status.REJECTED)
                .ifPresent(emails::passwordReset);
        }
        flash.addFlashAttribute("message", "If that email has an account, a reset link is on its way.");
        return "redirect:/login";
    }

    @GetMapping("/reset")
    String resetPage(@RequestParam String token, Model model) {
        model.addAttribute("token", token);
        return "reset";
    }

    @PostMapping("/reset")
    String reset(@RequestParam String token, @RequestParam String password,
                 Model model, RedirectAttributes flash) {
        if (password.length() < 10 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            model.addAttribute("token", token);
            model.addAttribute("error", "The password needs 10 to 72 characters.");
            return "reset";
        }
        var owner = tokens.consume(token, TokenPurpose.RESET_PASSWORD).flatMap(users::findById);
        if (owner.isEmpty()) {
            flash.addFlashAttribute("error", "That link has expired or was already used. Ask for a new one.");
            return "redirect:/forgot";
        }
        User user = owner.get();
        user.changePassword(encoder.encode(password));
        user.setEmailVerified(true); // the link proves they own the address
        users.save(user);
        flash.addFlashAttribute("message", "Password changed. Sign in with the new one.");
        return "redirect:/login";
    }

    @PostMapping("/account/delete")
    String delete(@RequestParam String password, @RequestParam(defaultValue = "false") boolean confirm,
                  Principal principal, HttpServletRequest request, RedirectAttributes flash)
            throws ServletException {
        User me = current.of(principal);
        if (me.getRole() == Role.ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!limiter.allow("delete:" + me.getId(), 5) || !confirm
                || !encoder.matches(password, me.getPasswordHash())) {
            flash.addFlashAttribute("error", "Account not deleted. Check your password and tick the box.");
            return "redirect:/profile";
        }
        deletion.delete(me.getId());
        request.logout();
        flash.addFlashAttribute("message", "Your account has been deleted.");
        return "redirect:/login";
    }
}
