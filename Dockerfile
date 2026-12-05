# syntax=docker/dockerfile:1
# Imagen multi-etapa compartida por todos los microservicios.
# La etapa de compilacion es identica para todos, por lo que Docker la reutiliza desde cache
# y el proyecto Maven se compila una sola vez. Uso: --build-arg MODULE=<modulo>

FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /build
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q package -DskipTests -Dspotbugs.skip=true -Djacoco.skip=true

FROM eclipse-temurin:21-jre-alpine
ARG MODULE
ENV TZ=America/Bogota \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
RUN apk add --no-cache tzdata \
    && addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /build/${MODULE}/target/${MODULE}.jar app.jar
USER app
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
