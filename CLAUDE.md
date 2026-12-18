# LIFTR AI: notes for AI assistants

First-semester academic project: an AI fitness platform. The owner is a
beginner-to-intermediate developer, so keep code readable and explain
non-obvious Spring/React concepts in comments.

## Layout
- `backend/`  Spring Boot 3.5, Java 21, Maven. Package-by-feature under `com.liftr`
  (auth, user, fitness, nutrition, workout, plan, hydration, progress, dashboard, ai),
  shared code in `com.liftr.common` (security, config, exception).
- `frontend/` React 19 + Vite + Tailwind v4 + React Router + Axios + Recharts.
- `docs/` architecture notes. Schema lives only in Flyway migrations
  (`backend/src/main/resources/db/migration`).

## Rules
- Business logic in services, never in controllers. Controllers take and return DTOs, never entities.
- Never trust a user id from the request. Get the current user from the JWT
  and load records with "find by id AND user" so other users' records return 404.
- Never edit a migration that has run; add a new `V<n>__name.sql`.
- Secrets only from environment variables. Never commit `.env` files or keys.
- The AI never writes user data on its own; generated plans are drafts the user saves.
- Don't claim something works until it has been run or tested.

## Commands
- Database: `docker compose up -d` (Postgres 16 on 5432, db/user/password `liftr`)
- Backend: `cd backend && ./mvnw spring-boot:run` · tests: `./mvnw test`
- Frontend: `cd frontend && npm install && npm run dev` (http://localhost:5173)
