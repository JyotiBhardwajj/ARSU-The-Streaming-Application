# Build stage
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml ./
COPY mvnw ./
COPY .mvn .mvn
RUN chmod +x mvnw
RUN ./mvnw -q -DskipTests dependency:go-offline
COPY src src
RUN ./mvnw -q -DskipTests package

# Run stage
FROM eclipse-temurin:17-jre-jammy
RUN apt-get update && \
    apt-get install -y --no-install-recommends ffmpeg curl && \
    rm -rf /var/lib/apt/lists/*

# Create a non-root group and user
RUN groupadd -g 1001 spring && \
    useradd -u 1001 -g spring -m spring

WORKDIR /app

COPY --from=build /app/target/arsu-0.0.1-SNAPSHOT.jar /app/arsu.jar

# Pre-create Storage directories and assign permissions
RUN mkdir -p /app/Storage /app/Storage/raw /app/Storage/hls && \
    chown -R spring:spring /app

USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/arsu.jar"]
