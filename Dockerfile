FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /workspace
COPY . .

RUN ./gradlew --no-daemon clean bootJar \
    && mkdir -p /build-output \
    && cp "$(find build/libs -type f -name '*.jar' ! -name '*plain.jar' -print -quit)" /build-output/app.jar

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
COPY --from=build /build-output/app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
