# ---------- Build stage ----------
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app

# Copy pom and download dependencies
COPY pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline

# Copy source code and build JAR
COPY src ./src
RUN mvn -q -DskipTests clean package
RUN cp target/*.jar /app/app.jar

# ---------- Runtime stage ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Useful for health checks/debug
RUN apk add --no-cache curl

# Non-root user for safety
RUN addgroup -g 1000 appuser && adduser -D -s /bin/sh -u 1000 -G appuser appuser
USER appuser

COPY --from=build /app/app.jar /app/app.jar

ENV SERVER_PORT=8080
EXPOSE 8080

ENTRYPOINT ["sh","-c","java -jar /app/app.jar --server.port=${SERVER_PORT}"]
