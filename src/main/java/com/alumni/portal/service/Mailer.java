package com.alumni.portal.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Sends in the background, so response time does not reveal whether an account exists. */
@Component
public class Mailer {
    private static final Logger log = LoggerFactory.getLogger(Mailer.class);

    private final JavaMailSender sender;
    private final String from;
    private final boolean logOnly;

    public Mailer(JavaMailSender sender,
                  @Value("${app.mail.host}") String host,
                  @Value("${app.mail.from}") String from,
                  @Value("${app.url}") String url,
                  @Value("${app.mail.log}") boolean logOnly) {
        if (!logOnly && (host.isBlank() || from.isBlank() || url.isBlank())) {
            throw new IllegalStateException("Set MAIL_HOST, MAIL_FROM and APP_URL, or use the dev profile");
        }
        this.sender = sender;
        this.from = from;
        this.logOnly = logOnly;
    }

    @Async
    public void send(String to, String subject, String body) {
        if (logOnly) {
            log.info("Email to {}: {}\n{}", to, subject, body);
            return;
        }
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        try {
            sender.send(message);
        } catch (Exception e) {
            // the body holds a secret link, so it is not logged
            log.error("Could not send email: {}", e.getClass().getSimpleName());
        }
    }
}
