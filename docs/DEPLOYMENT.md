# Deploying LIFTR AI on Render (free)

Everything runs on Render from one Blueprint (`render.yaml`):

| Part | What it is |
|------|------------|
| `liftr-db` | Free PostgreSQL database |
| `liftr-ai` | One free web service built from the root `Dockerfile`. It builds the React site, packs it into the Spring Boot jar, and serves the website and the API from the same address. |

Because the site and the API share one address, there's no CORS setup and no API URL to configure.

## Before you start

- A Render account linked to GitHub, with access to the LIFTR-AI repo.
- Optional: a Gemini key from Google AI Studio. You type it into Render yourself; it never goes into Git.

## Steps

1. In Render, choose **New**, then **Blueprint**, and pick the LIFTR-AI repo (branch `main`).
2. Render reads `render.yaml` and lists the database and the web service. It asks for two values:
   - `GEMINI_API_KEY`: paste your key (or leave empty; the coach then answers from your logs).
   - `ADMIN_EMAILS`: the email you'll register with, to get the Admin page.
3. Click **Apply**. The first build takes about 5 to 10 minutes.
4. When `liftr-ai` shows **Live**, open its URL (like `https://liftr-ai.onrender.com`), register, and finish onboarding.

Every push to `main` redeploys automatically.

## Password reset emails (optional)

"Forgot password?" sends a one-time link by email. Render's free plan blocks normal
email ports, so LIFTR sends through Brevo's web API instead (free: 300 emails a day).

1. Sign up at brevo.com (free). Under **Senders**, add and verify the email address you want to send from (for example your Gmail).
2. Under **SMTP & API**, then **API keys**, create a key.
3. In Render, open **liftr-ai**, then **Environment**, and add `BREVO_API_KEY` (the key) and `MAIL_FROM` (the verified address). Save; Render redeploys.

Without these, the site still works, but reset emails are only written to the Render log.

## Monthly data PDF

Every user can download a PDF of their data any time (Settings, then Account).

Users are also asked once, on the Dashboard, whether they want a PDF of each month's data by
email. Those who say yes get it on the last day of every month from 8 pm India time, covering the
1st to the last day. They can switch it off in Settings. It needs the Brevo settings above.
Because the free server sleeps, `.github/workflows/keep-awake.yml` wakes it at 9 am and 9 pm
India time; if a month is missed, the first two days of the next month catch up. Each user
gets each month once (`monthly_export_log`).

This also keeps people's data safe when the free database expires after 30 days.

## Error tracking with Sentry (optional)

1. Make a free account at sentry.io and create a project (platform: Java or Spring Boot).
2. Copy its DSN (Settings > Client Keys). It looks like `https://abc@o123.ingest.us.sentry.io/456`.
3. In Render, add `SENTRY_DSN` with that value. After the redeploy, unexpected server errors
   and website crashes show up in Sentry with the stack trace.
4. Optional: if you made a second Sentry project for the website (platform: React), add its DSN
   as `SENTRY_FRONTEND_DSN`. Without it, the website reports to the same project as the server.

No personal data is sent: no IP addresses, cookies or request bodies, and link query strings
are removed. Without `SENTRY_DSN`, Sentry is switched off and its browser code isn't loaded.

## Support page (optional)

The Support page (`/support`) shows only the options you set. Add any of these in Render:

| Variable | Example | What it shows |
|----------|---------|---------------|
| `SUPPORT_UPI_ID` | `yourname@okaxis` | UPI QR code and a "Pay with a UPI app" button (₹49 to ₹499 or any amount) |
| `SUPPORT_UPI_NAME` | `Your Name` | the name UPI apps show before paying |
| `SUPPORT_STRIPE_URL` | `https://buy.stripe.com/...` | "Pay by card", for any country |
| `SUPPORT_COFFEE_URL` | `https://buymeacoffee.com/yourname` | "Buy a coffee" |

For Stripe, make a Payment Link in the Stripe dashboard (Payment Links > New, choose
"Customers choose what to pay") and paste its link. Money never passes through LIFTR's
server: UPI goes from the payer's app to your bank, and Stripe and Buy Me a Coffee run
their own checkout. Values that don't look right are left out (the log says which).
With none set, the Support link is hidden.

## Daily database backups

`.github/workflows/db-backup.yml` runs every night at 03:00 India time. It dumps the
database, encrypts the file with your passphrase, and keeps it for 30 days under the
workflow run (Actions > Database backup > a run > Artifacts). Set it up once:

1. In Render, open **liftr-db** > **Connect** and copy the **External Database URL**.
2. In GitHub, open the repo's **Settings > Secrets and variables > Actions** and add:
   `DATABASE_URL` (that URL) and `BACKUP_PASSPHRASE` (a long password you make up).
   Keep the passphrase safe: without it the backups can't be opened.
3. Run it once by hand: **Actions > Database backup > Run workflow**.

To restore a backup (needs PostgreSQL tools and gpg on your computer):

```bash
unzip liftr-db-2027-01-10.dump.gpg.zip
gpg --decrypt --output liftr.dump liftr-db-2027-01-10.dump.gpg   # asks for the passphrase
pg_restore --clean --if-exists --no-owner --dbname "<External Database URL>" liftr.dump
```

## Things to know about the free plan

- **The free database expires 30 days after it's created.** Render emails you before then.
  To keep your data, upgrade the database, or move to a free Neon database and set
  `DB_URL` (JDBC form, e.g. `jdbc:postgresql://<host>/<db>?sslmode=require`), `DB_USERNAME`
  and `DB_PASSWORD` on the web service.
- The web service sleeps after 15 minutes without visits. The next visit takes about a minute to wake it.
- 512 MB of memory; the Dockerfile keeps Java within that.

## Checking it works

- Register, finish onboarding, log a food, a workout and some water.
- Open the AI Coach. With a key you get AI answers; without one, answers come "From your logs".
- If the coach falls back with a key set, open the service's **Logs** in Render and look for
  `AI provider call failed:`. It shows Google's reason (bad key, quota, overloaded).
- Swagger is off in production on purpose; use it locally at http://localhost:8080/swagger-ui.html.

## Browser extension

In the extension's settings, set the API address and the website address to your Render URL.
`CORS_ALLOWED_ORIGINS` is already `chrome-extension://*` in the Blueprint.

## Environment variables

| Variable | Required | Notes |
|----------|----------|-------|
| `SPRING_PROFILES_ACTIVE` | yes | `prod` (set by the Blueprint) |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | yes | filled from `liftr-db` by the Blueprint |
| `SUPPORT_UPI_ID`, `SUPPORT_UPI_NAME`, `SUPPORT_STRIPE_URL`, `SUPPORT_COFFEE_URL` | no | Support page options; unset ones are hidden |
| `SENTRY_DSN` | no | error tracking; empty switches it off |
| `SENTRY_FRONTEND_DSN` | no | separate Sentry project for the website; defaults to `SENTRY_DSN` |
| `DB_URL` | no | a full JDBC URL; overrides the host/port/name above (e.g. Neon) |
| `JWT_SECRET` | yes | generated by Render |
| `CORS_ALLOWED_ORIGINS` | yes | `chrome-extension://*`; add other sites comma-separated if needed |
| `GEMINI_API_KEY` | no | turns on AI |
| `ADMIN_EMAILS` | no | comma-separated emails that get the Admin page |
| `BREVO_API_KEY`, `MAIL_FROM` | no | send password reset emails through Brevo |
| `MONTHLY_EXPORT_ENABLED` | no | default `true`; set `false` to stop the monthly emails |
| `APP_BASE_URL` | no | site address used in reset links; Render's own address by default |
| `AI_MODEL` | no | default `gemini-3.8-flash` |
| `AI_TIMEOUT` | no | default `40s`; after this the coach answers from your logs |
| `AI_REQUESTS_PER_HOUR` | no | default 20 per user |
| `JWT_EXPIRATION_MINUTES` | no | default 1440 (1 day) |
