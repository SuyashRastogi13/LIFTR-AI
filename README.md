# LIFTR AI

An AI-powered personal fitness and lifestyle platform: track nutrition, workouts,
hydration and body progress, and get guidance from an AI coach that reads your own data.

> Work in progress. A full README (features, screenshots, API docs, deployment) comes at the end of the project.

## Tech stack
- **Frontend:** React, Vite, Tailwind CSS, React Router, Axios, Recharts, Lucide icons
- **Backend:** Java 21, Spring Boot 3.5, Spring Security + JWT, Spring Data JPA, Flyway, Spring AI
- **Database:** PostgreSQL 16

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

Health check: http://localhost:8080/actuator/health · API docs: http://localhost:8080/swagger-ui.html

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
