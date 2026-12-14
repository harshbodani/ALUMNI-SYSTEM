# Alumni Portal

A portal where students and alumni of a college connect. Java 21, Spring Boot, Thymeleaf and PostgreSQL.

## Features

- Registration with email confirmation and admin approval; student, alumni and admin roles
- Password reset by email, and account deletion
- Alumni directory with search by name, skill, company or location
- Achievement feed with photos
- Mentorship requests, with mentors ranked by shared skills
- Job and internship board
- Events with RSVP

## Run it on your computer

You need Java 21 and Maven. The `dev` profile uses a local file database, so PostgreSQL is not needed.

```bash
export ADMIN_EMAIL=you@example.com
export ADMIN_PASSWORD='choose-a-long-password'   # 12 characters or more
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

In the `dev` profile, confirmation and reset links are printed in the console instead of emailed.

Open http://localhost:8080 and sign in with the admin account to approve new registrations.

## Deploy

Build with the included `Dockerfile` and set these environment variables:

| Variable | Meaning |
|---|---|
| `DB_URL` | `jdbc:postgresql://host:5432/database` |
| `DB_USERNAME`, `DB_PASSWORD` | Database login |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | First admin account, created at startup |
| `APP_URL` | Public address of the site, such as `https://alumni.example.com` |
| `MAIL_HOST`, `MAIL_PORT` | SMTP server (port defaults to 587, STARTTLS required) |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP login |
| `MAIL_FROM` | Sender address |
| `APP_ZONE` | Time zone for events (default `Asia/Kolkata`) |

Serve it over HTTPS only: the session cookie is marked secure.

## Security

Passwords are stored as BCrypt hashes. Forms carry CSRF tokens, page output is escaped, uploads are
checked by content, and five wrong passwords block that email from that address for 15 minutes.

## Not built yet

Chat, forums, notifications and content reporting.

The original idea document is in `docs/SIH1633.docx`.
