package com.alumni.portal.web;

import com.alumni.portal.model.User;
import com.alumni.portal.service.CurrentUser;
import java.security.Principal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Makes the signed-in user available to every page as "me". */
@ControllerAdvice
public class GlobalModel {
    private final CurrentUser current;

    public GlobalModel(CurrentUser current) {
        this.current = current;
    }

    @ModelAttribute
    void addMe(Principal principal, Model model) {
        if (principal != null) {
            User me = current.of(principal);
            model.addAttribute("me", me);
        }
    }
}
