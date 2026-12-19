# Security notes

What protects LIFTR AI, and what is still left to do.

## In place

- **Passwords** are hashed with BCrypt (never stored or logged in plain text). 8 to 72 characters, with a letter and a number.
- **Login tokens (JWT)** are signed with `JWT_SECRET` (Render generates it) and last 24 hours. Each token carries a short fingerprint of the password hash. Changing or resetting the password makes every older token stop working, so other devices are signed out. The device that changed it gets a new token.
- **Every request re-checks the account**: a deleted account's token stops working, and the admin role is read from the database, so promoting or demoting someone works at once.
- **Each user only sees their own data**: every query is filtered by the user id from the token, never an id sent by the browser.
- **Admin pages** need the ADMIN role, and the admin service checks the database again.
- **Password reset**: random 32-byte token, only its hash is stored, works once, expires in 30 minutes, at most 3 per account per hour. The reply is the same whether the email exists or not.
- **Rate limits**: 5 wrong passwords per email in 15 minutes locks that email. Per IP address: 20 sign-ups an hour, 60 logins per 15 minutes, 10 password-reset requests an hour (all configurable with `app.rate-limit.*`). AI: 20 requests per user per hour.
- **Input checks** on every request body (lengths, ranges, list sizes); date ranges at most 366 days; page sizes capped.
- **Headers**: Content Security Policy (scripts only from this site, no framing), HSTS, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: same-origin`, Permissions-Policy.
- **Errors** never show stack traces. Swagger and API docs are off in production; Actuator only exposes `/actuator/health`.
- **Secrets** come from environment variables only; none are in the Git history. The Docker image runs as a non-root user.
- **CORS** allows only the site itself plus any origins listed in `CORS_ALLOWED_ORIGINS`. Login uses a header token, not cookies, so other sites can't act as a signed-in user.

## Known limits (fine for a student project, worth knowing)

- There is no email verification. Anyone can sign up with any address (the per-IP limit stops mass sign-ups). Because of this, make sure the email in `ADMIN_EMAILS` is already registered by you, so nobody else can claim it.
- Sign-up says "this email already exists", which tells people an address is registered.
- Locking an email after 5 wrong passwords also means someone could lock you out for 15 minutes on purpose.
- The login token is kept in the browser's localStorage. The Content Security Policy and the lack of raw HTML rendering make stealing it hard, but an httpOnly cookie would be stronger.
- Rate limits are kept in memory, so a restart resets them. That's fine for one server.
