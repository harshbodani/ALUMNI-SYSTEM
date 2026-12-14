package com.alumni.portal.web;

import com.alumni.portal.model.Status;
import com.alumni.portal.repo.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Ends the session of an account that was suspended, deleted or had its password reset since sign-in. */
@Configuration
public class ActiveAccountInterceptor implements WebMvcConfigurer, HandlerInterceptor {
    private final UserRepository users;

    public ActiveAccountInterceptor(UserRepository users) {
        this.users = users;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).excludePathPatterns("/app.css", "/error");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        var principal = request.getUserPrincipal();
        if (principal == null) return true;
        var session = request.getSession(false);
        Object signedInVersion = session == null ? null : session.getAttribute("sessionVersion");
        int version = signedInVersion instanceof Integer v ? v : 0;
        boolean active = users.findByEmail(principal.getName())
            .map(u -> u.getStatus() == Status.APPROVED && u.getSessionVersion() == version).orElse(false);
        if (active) return true;
        if (session != null) session.invalidate();
        response.sendRedirect(request.getContextPath() + "/login?error");
        return false;
    }
}
