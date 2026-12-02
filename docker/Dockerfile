# Stage 1: Build Application
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

COPY app/pom.xml ./pom.xml

RUN mvn -B dependency:go-offline

COPY app/src ./src

RUN mvn -B clean verify

# Stage 2: Runtime Image
FROM eclipse-temurin:21-jre-jammy

LABEL maintainer="Balaeswara Reddy"
LABEL application="enterprise-devops-demo"
LABEL version="1.0.0"

WORKDIR /app

RUN groupadd --system --gid 10001 appgroup \
    && useradd --system --uid 10001 \
    --gid appgroup --no-create-home appuser

COPY --from=builder --chown=10001:10001 \
    /build/target/devops-demo-1.0.0.jar \
    /app/app.jar

USER 10001:10001

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]