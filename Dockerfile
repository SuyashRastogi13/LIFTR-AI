# One image with the whole app: the React site is built, packed into the
# Spring Boot jar, and served from the same address as the API. That means one
# Render service, no CORS setup for the website, and no API address to configure.

# ---- 1. Build the website ----
FROM node:22-alpine AS web
WORKDIR /web
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
# Empty base URL: the site calls /api on the same address it was loaded from.
ENV VITE_API_BASE_URL=""
RUN npm run build

# ---- 2. Build the backend ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY backend/src ./src
COPY --from=web /web/dist ./src/main/resources/static
# Tests run in CI and locally against PostgreSQL; the image build skips them.
RUN mvn -q -B -DskipTests package

# ---- 3. Run ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S liftr && adduser -S liftr -G liftr
USER liftr
COPY --from=build /app/target/liftr-backend-*.jar app.jar
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
