package com.alumni.portal.web;

import com.alumni.portal.model.Role;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

/** Input accepted from the browser. Controllers never bind straight onto database entities. */
public final class Forms {
    private static final String WEB_URL = "^https?://[^\\s]+$";

    private Forms() {}

    public record Register(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @Size(min = 10, max = 72) String password,
        @NotNull Role role,
        @Size(max = 500) String skills) {}

    public record Profile(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 150) String headline,
        @Size(max = 100) String company,
        @Size(max = 100) String location,
        @Size(max = 500) String skills,
        @Size(max = 300) @Pattern(regexp = "^$|" + WEB_URL) String linkedin,
        @Size(max = 1000) String bio,
        boolean mentorAvailable) {}

    public record NewJob(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 100) String company,
        @NotBlank @Size(max = 100) String location,
        @NotBlank @Size(max = 3000) String description,
        @NotBlank @Size(max = 300) @Pattern(regexp = WEB_URL) String applyUrl) {}

    public record NewEvent(
        @NotBlank @Size(max = 150) String title,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startsAt,
        @NotBlank @Size(max = 150) String location,
        @NotBlank @Size(max = 3000) String description) {}
}
