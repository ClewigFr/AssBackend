# syntax=docker/dockerfile:1
# Layers go from what changes least to what changes most, so a change only rebuilds from
# its own layer down: a code edit reuses the Gradle distribution and every dependency, and
# the image ships the libraries and the application as separate layers, so a code change
# pushes (and the Raspberry Pi pulls) the 0.7 MB application jar, not 47 MB of libraries.

# The jars don't depend on the CPU, so they're built on the build machine's platform
# (fast even when the image targets arm64), and only the runtime stage is arm64.
FROM --platform=$BUILDPLATFORM eclipse-temurin:17-jdk AS build
WORKDIR /src
# Gradle itself, then every dependency (libraries and Kotlin compiler), from the build
# files only: this layer is rebuilt when a version changes, not when the code does
COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle gradle
RUN ./gradlew --no-daemon -q resolveDependencies
# Resources change less often than the code
COPY resources resources
COPY src src
# installDist: the application jar and its libraries side by side in build/install/.../lib.
# The application jar is moved apart so the runtime stage can copy the two separately.
RUN ./gradlew --no-daemon -q --offline installDist \
 && mkdir /out \
 && mv build/install/anonymoussimplestats/lib /out/lib \
 && mkdir /out/app \
 && mv /out/lib/anonymoussimplestats-*.jar /out/app/

FROM eclipse-temurin:17-jre
RUN useradd --system --uid 10001 ass
ENV KTOR_ENV=prod PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080 && printf "GET /health HTTP/1.0\r\n\r\n" >&3 && head -1 <&3 | grep -q " 200 "'
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-XX:MaxRAMPercentage=75", "-Xss512k", "-XX:+ExitOnOutOfMemoryError", \
  "-cp", "/app/ass/*:/app/lib/*", "io.ktor.server.netty.EngineMain"]
USER ass
# Libraries first (they change with a version bump), the application last (every commit)
COPY --from=build /out/lib /app/lib
COPY --from=build /out/app /app/ass
