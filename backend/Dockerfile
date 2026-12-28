# ==============================================================================
# EduCloud Backend — Multi-stage Dockerfile (Java 21 + Spring Boot 3.5.16)
# ==============================================================================

# --- Stage 1: Build JAR ---
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

# Leverage Docker layer caching for dependencies
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

# --- Stage 2: Minimal JRE Runtime ---
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Create non-root user and writable local uploads directory
RUN addgroup -S educloud && adduser -S educloud -G educloud \
    && mkdir -p /app/uploads \
    && chown -R educloud:educloud /app

COPY --from=build --chown=educloud:educloud /workspace/target/educloud-backend-*.jar /app/app.jar

USER educloud

EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"
ENV STORAGE_LOCAL_DIR="/app/uploads"

HEALTHCHECK --interval=20s --timeout=5s --start-period=45s --retries=5 \
    CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
