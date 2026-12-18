# Two-stage build: the first image has Maven and the JDK to compile; the second
# only has the Java runtime and the finished jar, so it is much smaller.

# ---- 1. Build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Copy pom.xml first and download dependencies: Docker caches this layer,
# so later builds only re-download when pom.xml changes.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
# Tests run in CI/locally against PostgreSQL; the image build skips them.
RUN mvn -q -B -DskipTests package

# ---- 2. Run ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# Run as a normal user, not root.
RUN addgroup -S liftr && adduser -S liftr -G liftr
USER liftr
COPY --from=build /app/target/liftr-backend-*.jar app.jar
ENV SPRING_PROFILES_ACTIVE=prod
# Render (and most hosts) pass the port in $PORT; application.yml reads it.
EXPOSE 8080
# MaxRAMPercentage keeps Java inside small free-tier memory limits.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
