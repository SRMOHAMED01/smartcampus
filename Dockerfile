# syntax=docker/dockerfile:1
FROM node:22-alpine AS web
WORKDIR /web
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm test && npm run build

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
COPY --from=web /web/dist ./frontend/dist
RUN mvn -B verify

FROM eclipse-temurin:17-jre-alpine
ARG VERSION=1.0
LABEL org.opencontainers.image.title="SmartCampus" org.opencontainers.image.version="${VERSION}"
WORKDIR /app
RUN addgroup -S appgroup && adduser -S -u 10001 appuser -G appgroup
COPY --from=build /build/target/smartcampus.jar /app/smartcampus.jar
ENV JAVA_OPTS="-Xms64m -Xmx256m"
ENV PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=8s --start-period=20s --retries=3 \
  CMD wget -qO- http://127.0.0.1:${PORT}/ready || exit 1
USER 10001
ENTRYPOINT ["sh", "-c", "exec java ${JAVA_OPTS} -jar /app/smartcampus.jar ${PORT}"]
