package com.alumni.portal.web;

import com.alumni.portal.model.*;
import com.alumni.portal.repo.*;
import com.alumni.portal.service.CurrentUser;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Jobs and events. Alumni and admins publish; everyone signed in can read and RSVP. */
@Controller
public class OpportunityController {
    private final JobRepository jobs;
    private final EventRepository events;
    private final CurrentUser current;
    private final ZoneId zone;

    public OpportunityController(JobRepository jobs, EventRepository events, CurrentUser current,
                                 @Value("${app.zone}") String zone) {
        this.jobs = jobs;
        this.events = events;
        this.current = current;
        this.zone = ZoneId.of(zone);
    }

    private User publisher(Principal principal) {
        User me = current.of(principal);
        if (me.getRole() == Role.STUDENT) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return me;
    }

    private void requireOwnerOrAdmin(User owner, Principal principal) {
        User me = current.of(principal);
        if (me.getRole() != Role.ADMIN && !owner.getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    @GetMapping("/jobs")
    String jobs(Model model) {
        model.addAttribute("jobs", jobs.findAllByOrderByCreatedAtDesc());
        return "jobs";
    }

    @PostMapping("/jobs")
    String addJob(@Valid @ModelAttribute("form") Forms.NewJob f, BindingResult result,
                  Principal principal, RedirectAttributes flash) {
        User me = publisher(principal);
        if (result.hasErrors()) {
            flash.addFlashAttribute("error", "Fill every field. The apply link must start with https://");
        } else {
            jobs.save(new Job(me, f.title(), f.company(), f.location(), f.description(), f.applyUrl()));
        }
        return "redirect:/jobs";
    }

    @PostMapping("/jobs/{id}/delete")
    String deleteJob(@PathVariable Long id, Principal principal) {
        Job job = jobs.findById(id).orElseThrow(OpportunityController::notFound);
        requireOwnerOrAdmin(job.getPostedBy(), principal);
        jobs.delete(job);
        return "redirect:/jobs";
    }

    @GetMapping("/events")
    String events(Model model) {
        model.addAttribute("events", events.findByStartsAtAfterOrderByStartsAt(LocalDateTime.now(zone)));
        return "events";
    }

    @PostMapping("/events")
    String addEvent(@Valid @ModelAttribute("form") Forms.NewEvent f, BindingResult result,
                    Principal principal, RedirectAttributes flash) {
        User me = publisher(principal);
        if (result.hasErrors() || f.startsAt().isBefore(LocalDateTime.now(zone))) {
            flash.addFlashAttribute("error", "Fill every field and pick a date in the future.");
        } else {
            events.save(new Event(me, f.title(), f.startsAt(), f.location(), f.description()));
        }
        return "redirect:/events";
    }

    @PostMapping("/events/{id}/rsvp")
    String rsvp(@PathVariable Long id, Principal principal) {
        Event event = events.findById(id).orElseThrow(OpportunityController::notFound);
        Long me = current.of(principal).getId();
        if (!event.getAttendeeIds().remove(me)) event.getAttendeeIds().add(me);
        events.save(event);
        return "redirect:/events";
    }

    @PostMapping("/events/{id}/delete")
    String deleteEvent(@PathVariable Long id, Principal principal) {
        Event event = events.findById(id).orElseThrow(OpportunityController::notFound);
        requireOwnerOrAdmin(event.getCreatedBy(), principal);
        events.delete(event);
        return "redirect:/events";
    }
}
