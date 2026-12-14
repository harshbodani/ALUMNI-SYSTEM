# Alumni Portal

A portal where students and alumni of a college connect. Java 21, Spring Boot, Thymeleaf and PostgreSQL.

## Features

- Registration with admin approval; student, alumni and admin roles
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

Open http://localhost:8080 and sign in with the admin account to approve new registrations.

## Deploy

Build with the included `Dockerfile` and set these environment variables:

| Variable | Meaning |
|---|---|
| `DB_URL` | `jdbc:postgresql://host:5432/database` |
| `DB_USERNAME`, `DB_PASSWORD` | Database login |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | First admin account, created at startup |
| `APP_ZONE` | Time zone for events (default `Asia/Kolkata`) |

Serve it over HTTPS only: the session cookie is marked secure.

## Security

Passwords are stored as BCrypt hashes. Forms carry CSRF tokens, page output is escaped, uploads are
checked by content, and five wrong passwords block that email from that address for 15 minutes.

## Not built yet

Email verification, password reset, account deletion by the user, chat, forums and notifications.
Add the first three before opening this to many real users.

The original idea document is in `docs/SIH1633.docx`.
