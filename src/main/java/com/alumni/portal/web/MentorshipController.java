package com.alumni.portal.web;

import com.alumni.portal.model.*;
import com.alumni.portal.repo.*;
import com.alumni.portal.service.CurrentUser;
import java.security.Principal;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class MentorshipController {
    public record Match(User mentor, List<String> shared) {}

    private final MentorshipRepository requests;
    private final UserRepository users;
    private final CurrentUser current;

    public MentorshipController(MentorshipRepository requests, UserRepository users, CurrentUser current) {
        this.requests = requests;
        this.users = users;
        this.current = current;
    }

    static Set<String> skills(User user) {
        if (user.getSkills() == null) return Set.of();
        return Arrays.stream(user.getSkills().toLowerCase(Locale.ROOT).split(","))
            .map(String::strip).filter(s -> !s.isEmpty())
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @GetMapping("/mentorship")
    String page(Principal principal, Model model) {
        User me = current.of(principal);
        if (me.getRole() == Role.STUDENT) {
            Set<String> mine = skills(me);
            model.addAttribute("matches",
                users.findByRoleAndStatusAndMentorAvailableTrue(Role.ALUMNI, Status.APPROVED).stream()
                    .map(m -> new Match(m, skills(m).stream().filter(mine::contains).toList()))
                    .sorted(Comparator.comparingInt((Match m) -> m.shared().size()).reversed()
                        .thenComparing(m -> m.mentor().getName()))
                    .toList());
            model.addAttribute("requests", requests.findByStudentIdOrderByCreatedAtDesc(me.getId()));
        } else {
            model.addAttribute("requests", requests.findByMentorIdOrderByCreatedAtDesc(me.getId()));
        }
        return "mentorship";
    }

    @PostMapping("/mentorship")
    String request(@RequestParam Long mentorId, @RequestParam String message,
                   Principal principal, RedirectAttributes flash) {
        User me = current.of(principal);
        if (me.getRole() != Role.STUDENT) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        User mentor = users.findById(mentorId)
            .filter(m -> m.getRole() == Role.ALUMNI && m.getStatus() == Status.APPROVED && m.isMentorAvailable())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String text = message.strip();
        if (text.isEmpty() || text.length() > 1000) {
            flash.addFlashAttribute("error", "Write a message of 1 to 1000 characters.");
        } else if (requests.existsByStudentIdAndMentorIdAndStatusIn(me.getId(), mentorId,
                List.of(RequestStatus.PENDING, RequestStatus.ACCEPTED))) {
            flash.addFlashAttribute("error", "You already have a request with this mentor.");
        } else {
            requests.save(new MentorshipRequest(me, mentor, text));
            flash.addFlashAttribute("message", "Request sent.");
        }
        return "redirect:/mentorship";
    }

    @PostMapping("/mentorship/{id}/answer")
    String answer(@PathVariable Long id, @RequestParam boolean accept, Principal principal) {
        User me = current.of(principal);
        MentorshipRequest request = requests.findById(id)
            .filter(r -> r.getMentor().getId().equals(me.getId()) && r.getStatus() == RequestStatus.PENDING)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        request.setStatus(accept ? RequestStatus.ACCEPTED : RequestStatus.DECLINED);
        requests.save(request);
        return "redirect:/mentorship";
    }
}
