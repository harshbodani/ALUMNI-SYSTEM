package com.alumni.portal.web;

import com.alumni.portal.model.*;
import com.alumni.portal.repo.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final UserRepository users;

    public AdminController(UserRepository users) {
        this.users = users;
    }

    @GetMapping
    String admin(Model model) {
        model.addAttribute("pending", users.findByStatusOrderByCreatedAt(Status.PENDING));
        model.addAttribute("approved", users.findByStatusOrderByCreatedAt(Status.APPROVED));
        model.addAttribute("rejected", users.findByStatusOrderByCreatedAt(Status.REJECTED));
        return "admin";
    }

    @PostMapping("/users/{id}")
    String decide(@PathVariable Long id, @RequestParam boolean approve) {
        User user = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (user.getRole() == Role.ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        user.setStatus(approve ? Status.APPROVED : Status.REJECTED);
        users.save(user);
        return "redirect:/admin";
    }
}
