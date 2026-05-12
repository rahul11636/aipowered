# ── Build Stage (Iska naam 'backend-build' rakha hai) ──
FROM maven:3.9.6-eclipse-temurin-21 AS backend-build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn clean package -DskipTests -q

# ── Runtime Stage ─────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Repository ko http mein badal kar ffmpeg install karna
RUN sed -i 's/https/http/g' /etc/apk/repositories && \
    apk update && \
    apk add --no-cache ca-certificates ffmpeg && \
    update-ca-certificates

# Create upload directory
RUN mkdir -p /app/uploads

# Yahan humne '--from=backend-build' use kiya hai taaki upar wali stage se file aaye
COPY --from=backend-build /app/target/docuai-backend-*.jar app.jar

# Non-root user setup
RUN addgroup -S docuai && adduser -S docuai -G docuai
RUN chown -R docuai:docuai /app
USER docuai

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/api/v1/health || exit 1

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]