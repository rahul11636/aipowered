# ── STAGE 1: Build Stage ──
FROM maven:3.9.6-eclipse-temurin-21 AS backend-build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn clean package -DskipTests -q

# ── STAGE 2: Runtime Stage ──
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# ROOT user for installation
USER root

# SSL/TLS error fix for Office Network
RUN sed -i 's/https/http/g' /etc/apk/repositories && \
    apk update && \
    apk add --no-cache ca-certificates ffmpeg wget && \
    update-ca-certificates

# Create upload directory
RUN mkdir -p /app/uploads

# Yahan 'backend-build' wahi naam hai jo STAGE 1 mein 'AS' ke baad likha hai
COPY --from=backend-build /app/target/docuai-backend-*.jar app.jar

# Permission setup
RUN addgroup -S docuai && adduser -S docuai -G docuai
RUN chown -R docuai:docuai /app /app/uploads
USER docuai

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
  CMD wget -qO- http://localhost:8080/api/v1/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom -jar app.jar"]