# Stage 1 has the full JDK and builds the jar. Nothing from it ships except that jar.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
COPY src src
# The tests need Docker, so they run in GitHub Actions and not in here.
RUN sh gradlew bootJar --no-daemon
# Unpacked, the app starts much faster than from one nested jar, which matters on a small server.
RUN java -Djarmode=tools -jar build/libs/secure-llm-gateway-0.0.1-SNAPSHOT.jar extract --destination unpacked

# Stage 2 has only the Java runtime, which makes the image smaller and leaves less to attack.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home gateway
COPY --from=build /app/unpacked ./
USER gateway
EXPOSE 8080
# Settings for a small server, such as Render's free plan (512 MB, a tenth of a CPU).
# TieredStopAtLevel=1 gives up some top speed for a quicker start.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=50", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-XX:+ExitOnOutOfMemoryError", \
    "-jar", "secure-llm-gateway-0.0.1-SNAPSHOT.jar"]
