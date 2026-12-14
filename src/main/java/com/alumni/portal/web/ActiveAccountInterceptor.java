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

/** Ends the session of an account that an admin has suspended since it signed in. */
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
        boolean active = users.findByEmail(principal.getName())
            .map(u -> u.getStatus() == Status.APPROVED).orElse(false);
        if (active) return true;
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        response.sendRedirect(request.getContextPath() + "/login?error");
        return false;
    }
}
