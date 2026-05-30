# ---- Build Stage ----
FROM amazoncorretto:21-alpine AS builder

WORKDIR /app

# Copy Maven wrapper and pom first for dependency caching
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN ./mvnw dependency:go-offline -q

# Copy source and build, skipping tests (tests need DB)
COPY src/ src/
RUN ./mvnw package -DskipTests -q

# ---- Runtime Stage ----
FROM amazoncorretto:21-alpine

WORKDIR /app

COPY --from=builder /app/target/LearningPlatform-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
