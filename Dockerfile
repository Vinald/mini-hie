# Multi-stage build: the first stage has the full Maven + JDK toolchain
# needed to compile the app, the second stage only has a slim JRE to run
# the already-built jar. Keeps the final image small and avoids needing
# Maven/JDK installed on the host at all - "docker compose up" is enough.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Copy the pom first and download dependencies before copying source, so
# Docker can cache this layer and skip re-downloading every dependency on
# every rebuild when only source files change.
COPY pom.xml .
RUN mvn -q dependency:go-offline

COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/target/mini-hie-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
