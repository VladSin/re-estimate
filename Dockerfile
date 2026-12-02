FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Create non-root user
RUN addgroup -S appuser && \
    adduser -S -u 10001 -G appuser appuser && \
    mkdir -p /data/private-files && \
    chown -R appuser:appuser /app /data

# Copy application
COPY --chown=appuser:appuser build/libs/r-estimate-0.1.0-SNAPSHOT.jar /app/app.jar

USER 10001

EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/app.jar"]