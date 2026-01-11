FROM gradle:8.7-jdk21 AS builder
WORKDIR /workspace
COPY gradlew ./
COPY gradle ./gradle
COPY build.gradle.kts settings.gradle.kts ./
COPY src ./src
RUN chmod +x gradlew && ./gradlew bootJar --no-daemon

FROM eclipse-temurin:21-jre AS runner
WORKDIR /app
COPY --from=builder /workspace/build/libs/*.jar /app/worker.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/worker.jar"]
