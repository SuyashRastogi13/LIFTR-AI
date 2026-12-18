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
