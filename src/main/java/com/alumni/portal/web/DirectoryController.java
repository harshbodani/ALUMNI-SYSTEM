package com.alumni.portal.web;

import com.alumni.portal.repo.UserRepository;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class DirectoryController {
    private final UserRepository users;

    public DirectoryController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/directory")
    String directory(@RequestParam(defaultValue = "") String q,
                     @RequestParam(defaultValue = "0") int page, Model model) {
        String term = q.trim().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
        model.addAttribute("q", q);
        model.addAttribute("results",
            users.searchAlumni("%" + term + "%", PageRequest.of(Math.max(page, 0), 20)));
        return "directory";
    }
}
