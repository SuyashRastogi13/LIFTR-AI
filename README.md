# LIFTR AI

An AI-powered personal fitness platform. Track what you eat, your workouts, water
and body measurements, follow a weekly training plan, and ask an AI coach that reads
your own logs for advice.

**Live site:** https://liftr-ai.onrender.com (free plan: the first visit after a quiet spell takes about a minute to wake up)

Built as a first-semester academic project with a React frontend, a Spring Boot
backend and PostgreSQL.

**Try it without signing up:** open the live site and press **Try as guest**. You get a private account with two weeks of sample data that disappears after 24 hours.

![Dashboard](docs/screenshots/dashboard.png)

### Highlights

- AI coach that reads your own food, workout and water logs (Google Gemini through Spring AI)
- Calorie, protein and water targets worked out from your body stats, plus a creatine-aware water goal
- Workouts, weekly plans, personal records, a rest timer and lift charts
- XP, levels, day streaks and 14 badges, with a shareable progress card
- Monthly PDF report by email, one-click unsubscribe, and delete-your-account
- Guest mode, installable app (PWA), dark mode, admin panel and cookie-free visitor stats
- Security first: JWT, per-user data checks, rate limits, strict security headers

## Features

| Area | What you can do |
|------|-----------------|
| **Account** | Register, log in (JWT), change password, and reset a forgotten password with a one-time email link. Five wrong passwords lock that email for 15 minutes. |
| **Your data** | Download a summary of this month so far from the Dashboard, or everything from Settings. Users who opt in get each month's PDF by email on the last day of the month. Every email has a one-click unsubscribe link, and you can delete your account and all its data in Settings. |
| **Guest mode** | “Try as guest” opens a private account with two weeks of sample data, no email needed. Guests can use every page; emails, share links, suggestions and password changes need a saved account, and the AI is limited to 5 requests an hour. Save it any time to keep the data; otherwise it's deleted after 24 hours. |
| **New users** | A short walkthrough on the first visit to the Dashboard. Privacy policy and terms pages are linked from sign-up. Support, Privacy, Terms and shared progress pages have a back button to the dashboard or home page. |
| **Share progress** | Make a picture of your level, XP, streak and badges with a link anyone can open. Share it to WhatsApp, Telegram, Reddit, X, Facebook or LinkedIn, download the picture for Instagram, or paste the link in Discord, where the card shows as the preview. |
| **Support page** | Optional tips through UPI (QR code and app link), a Stripe Payment Link or Buy Me a Coffee. Each shows only when its setting is filled in; payments never pass through the server. |
| **Suggestions** | Send an idea or report a problem from the Suggestions page. Admins see each one with the sender's email. |
| **XP and badges** | Earn XP for workouts, personal records, weigh-ins and days you log food, hit protein or reach your water goal. Level up, keep a day streak and collect 14 badges. XP is worked out from your logs, so it can't drift. |
| **Training tools** | Lift progress chart per exercise, a rest timer that beeps between sets, and an optional reminder when a planned workout isn't logged. |
| **Site guide** | A round help button in the corner answers “where do I…?” questions and jumps to the right page. It runs in the browser from a built-in list, with no AI key. |
| **Onboarding** | Enter age, height, weight, sex, goal, activity level and experience. The app works out BMI, BMR (Mifflin-St Jeor), TDEE and daily calorie, protein, carb, fat and water targets. You can override the targets later. |
| **Nutrition** | Search 58 common foods or add a custom one, log by meal and servings, edit or delete entries, see daily totals against targets and a 14-day chart. |
| **Workouts** | Log sessions with exercises, sets, reps and weight from a 45-exercise library. History, personal records, weekly stats and a training streak. |
| **Plans** | Build a weekly plan, start from one of three templates, or generate one with AI. The active plan shows as "today's workout" and can be marked done in one click. |
| **Hydration** | Quick-add water, daily goal, 14-day history. Turn on "I take creatine" and the app suggests a goal from your body weight (35 ml per kg, plus about 750 ml with creatine), which you can use or change. Optional reminders to drink. |
| **Meal ideas** | Three meal ideas that fit what's left of today's calories and protein and your diet preference. You choose whether to log one. |
| **Progress** | Weight and body measurements over a week, month, quarter or all time. Compare any two periods (this week vs last, this month vs last, or your own dates). |
| **Dashboard** | Today's numbers, today's workout, recent activity and four charts. |
| **AI Coach** | Chat that uses your profile and last 7 days of logs, with saved chats you can reopen or delete, plus an AI plan generator that returns an editable draft. |
| **Admin** | Users listed in `ADMIN_EMAILS` get an Admin page: app stats, suggestions, edit the shared food list, and make other users admins. |
| **Reliability** | Optional Sentry error tracking (`SENTRY_DSN`), a daily encrypted database backup through GitHub Actions, and cookie-free visitor stats on the Admin page. |
| **Install and extension** | Install LIFTR as an app (PWA) from the browser. A Chrome extension in `extension/` logs water or a food and shows today's totals from the toolbar. |

<table>
<tr>
<td><img src="docs/screenshots/nutrition.png" alt="Nutrition page"></td>
<td><img src="docs/screenshots/dashboard-dark.png" alt="Dashboard in dark mode"></td>
</tr>
<tr>
<td><img src="docs/screenshots/workouts.png" alt="Workouts page"></td>
<td><img src="docs/screenshots/landing.png" alt="Landing page"></td>
</tr>
<tr>
<td><img src="docs/screenshots/meals.png" alt="Meal ideas page"></td>
<td><img src="docs/screenshots/hydration.png" alt="Hydration page with creatine goal"></td>
</tr>
<tr>
<td><img src="docs/screenshots/coach.png" alt="AI Coach with saved chats"></td>
<td><img src="docs/screenshots/extension.png" alt="Browser extension popup" width="260"></td>
</tr>
<tr>
<td><img src="docs/screenshots/achievements.png" alt="Achievements page with XP, streak and badges"></td>
<td><img src="docs/screenshots/share-card.png" alt="Shareable progress card"></td>
</tr>
</table>

## Tech stack

- **Frontend:** React 19, Vite, Tailwind CSS v4 (light and dark themes), React Router, Axios, Recharts, Lucide icons
- **Backend:** Java 21, Spring Boot 3.5, Spring Security with JWT (jjwt), Spring Data JPA, Flyway, Spring AI 1.1 (Google Gemini), springdoc OpenAPI
- **Database:** PostgreSQL 16
- **Tests:** JUnit 5, Mockito, MockMvc against a real PostgreSQL (72 tests)
- **Deployment:** Docker, Render (one web service for site + API, plus PostgreSQL), GitHub Actions CI

## How it fits together

```
Browser (React, served by the same Render service)
   │  HTTPS + JSON, "Authorization: Bearer <JWT>", "X-Timezone"
   ▼
Spring Boot API (Docker on Render)
   ├─ JwtAuthFilter ─ checks the token and sets the current user
   ├─ Controllers ── take and return DTOs only, no business logic
   ├─ Services ───── all rules and calculations; every lookup is "by id AND user"
   ├─ Repositories ─ Spring Data JPA
   └─ AiGateway ──── the only class that calls Gemini (via Spring AI)
   ▼
PostgreSQL (Render) ── schema owned by Flyway migrations
```

Backend code is grouped by feature under `com.liftr`:
`auth`, `user`, `fitness`, `nutrition`, `workout`, `plan`, `hydration`, `progress`,
`dashboard`, `ai`, with shared security, config and error handling in `common`.

## Run it locally

Requirements: Java 21, Node 20+, Docker Desktop.

```bash
# 1. Start PostgreSQL
docker compose up -d

# 2. Start the backend (http://localhost:8080)
cd backend
./mvnw spring-boot:run

# 3. In a second terminal, start the frontend (http://localhost:5173)
cd frontend
npm install
npm run dev
```

Health check: http://localhost:8080/actuator/health · API docs (Swagger): http://localhost:8080/swagger-ui.html

### Run the tests

```bash
cd backend && ./mvnw test          # needs the database from step 1
cd frontend && npm run lint && npm run build
```

GitHub Actions runs both on every push (`.github/workflows/ci.yml`).

## Turn on the AI coach (optional)

The app runs without AI: the coach then answers from your own logs and the plan
generator offers a ready-made template. To use Google Gemini:

1. Create a free API key at https://aistudio.google.com/apikey (keep it private).
2. Start the backend with the key in an environment variable. Never put it in a file you commit.

```bash
# macOS / Linux
cd backend
GEMINI_API_KEY=your-key-here ./mvnw spring-boot:run
```

Optional settings: `AI_MODEL` (default `gemini-3.8-flash`; a Flash-Lite model allows more
free requests per day) and `AI_REQUESTS_PER_HOUR` (per-user limit, default 20).

How the AI is kept safe and honest:
- The API key stays on the server. The browser only talks to the LIFTR API.
- Questions about steroids, other drugs or emergencies get a fixed safe answer and never reach the model.
- The system prompt limits it to general wellness advice and tells it to send medical questions to a professional.
- The AI can't write anything. Generated plans are drafts; they are only saved when you press Save.
- Every generated plan is checked: only real exercise ids, and sets, reps and rest are kept in safe ranges.
- If Gemini is down or out of quota, you get a summary of your logs or a template instead of an error.

## API overview

All endpoints except `/api/auth/*`, `/api/public/*`, `POST /api/email/unsubscribe` and the health check need a JWT. Full request and
response shapes are in Swagger when running locally.

| Area | Endpoints |
|------|-----------|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/guest`, `POST /api/auth/forgot-password`, `POST /api/auth/reset-password` |
| User | `GET /api/users/me`, `GET`/`PUT /api/users/profile`, `PUT /api/users/change-password`, `PUT /api/users/me/monthly-export`, `PUT /api/users/me/email-updates`, `DELETE /api/users/me`, `POST /api/users/me/claim`, `DELETE /api/users/me/guest`, `POST /api/email/unsubscribe` |
| Fitness | `GET /api/fitness/calculations`, `GET`/`PUT /api/fitness/targets` |
| Nutrition | `GET /api/foods?query=`, `POST`/`PUT`/`DELETE /api/nutrition/entries`, `GET /api/nutrition/daily`, `GET /api/nutrition/history` |
| Workouts | `GET /api/exercises`, `GET`/`POST`/`PUT`/`DELETE /api/workouts`, `GET /api/workouts/personal-records`, `GET /api/workouts/stats`, `GET /api/workouts/exercises/{id}/history` |
| Plans | `GET /api/workout-plans/templates`, `GET`/`POST`/`PUT`/`DELETE /api/workout-plans`, `POST /api/workout-plans/{id}/complete` |
| Hydration | `POST`/`DELETE /api/hydration/entries`, `GET /api/hydration/daily`, `GET /api/hydration/history`, `PUT /api/hydration/goal`, `GET /api/hydration/goal-suggestion`, `PUT /api/hydration/creatine` |
| Progress | `POST`/`PUT`/`DELETE /api/progress`, `GET /api/progress/history?range=`, `GET /api/progress/compare?aFrom=&aTo=&bFrom=&bTo=` |
| Dashboard | `GET /api/dashboard/summary` |
| Export | `GET /api/export/pdf`, `GET /api/export/pdf/month` |
| Suggestions | `POST /api/suggestions`, `GET /api/suggestions/mine` |
| Sharing | `POST /api/shares`, `GET /api/shares/mine`, `DELETE /api/shares/{id}`, public: `GET /api/public/shares/{slug}`, `GET /api/public/shares/{slug}/image.png`, page `GET /s/{slug}` |
| Public | `GET /api/public/config`, `GET /api/public/support`, `POST /api/public/visit` |
| Achievements | `GET /api/achievements` |
| AI | `GET /api/ai/status`, `POST /api/ai/chat`, `GET`/`DELETE /api/ai/conversations[/{id}]`, `POST /api/ai/meal-ideas`, `POST /api/ai/workout-plan` |
| Admin | `GET /api/admin/stats`, `GET /api/admin/users`, `PUT /api/admin/users/{id}/role`, `GET`/`POST`/`PUT`/`DELETE /api/admin/foods`, `GET /api/admin/suggestions`, `DELETE /api/admin/suggestions/{id}`, `GET /api/admin/visits` (ADMIN role only) |

Errors always come back in one shape:
`{"status": 400, "error": "...", "message": "...", "fields": {...}, "timestamp": "..."}`.

## Security

- Passwords are hashed with BCrypt; tokens are signed JWTs with a secret from the environment.
- The current user always comes from the token, never from the request. Records are loaded
  with "find by id and user", so another user's data returns 404.
- All input is validated on the server, whatever the browser checks.
- Login attempts and AI requests are rate-limited per user, and sign-up, login, password reset and guest accounts are limited per IP address.
- Changing your password signs out your other devices, and roles are always read from the database, not the token.
- Strict security headers: Content Security Policy, HSTS, no framing, `nosniff`, Referrer and Permissions policies.
- Guest accounts can't send emails, create share links or change passwords, and are deleted after 24 hours.
- In production (`prod` profile) every secret must be set or the app won't start, and Swagger is off.
- Secrets live only in environment variables; `.env` files are git-ignored.

More detail in [docs/SECURITY.md](docs/SECURITY.md).

## Deployment

Step-by-step guide for Render (free plan): [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).

## Known limits

- Food values are typical estimates; brands and recipes vary.
- Water reminders work while LIFTR is open in a tab or installed as an app; they aren't push notifications.
- The extension isn't on the Chrome Web Store; load it unpacked (see `extension/README.md`).
- Rate limits are kept in memory, so they reset when the server restarts (fine for one instance).
- The free Render plan sleeps when idle, so the first request after a break is slow.

## Ideas for later

Exercise form checking with the phone camera (pose detection in the browser), barcode scanning, push notifications when the app is closed, and publishing the extension.
