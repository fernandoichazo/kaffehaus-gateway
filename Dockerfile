ARG JAVA_VERSION=21.0.13.1_2
ARG ALPINE_VERSION=3.24
ARG ALPINE_PATCH=3.24.4

FROM eclipse-temurin:${JAVA_VERSION}-jdk-alpine-${ALPINE_VERSION} AS construccion
WORKDIR /fuente
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN --mount=type=cache,target=/root/.m2 \
    sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src/main src/main
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -q -B package -Dmaven.test.skip=true \
    && cp target/kaffehaus-gateway-*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --destination /extraido

FROM eclipse-temurin:${JAVA_VERSION}-jdk-alpine-${ALPINE_VERSION} AS runtime
COPY --from=construccion /extraido /extraido
RUN modulos="$(jdeps --ignore-missing-deps -q --recursive --multi-release 21 --print-module-deps \
        --class-path '/extraido/dependencies/lib/*:/extraido/snapshot-dependencies/lib/*' \
        /extraido/application/app.jar)" \
    && jlink --add-modules "$modulos,jdk.crypto.ec,jdk.localedata,jdk.zipfs,jdk.naming.dns,jdk.management,jdk.unsupported" \
        --include-locales=en,es --strip-debug --no-man-pages --no-header-files --compress=zip-6 --output /jre

FROM alpine:${ALPINE_PATCH}
ARG JAVA_VERSION
LABEL org.opencontainers.image.title="kaffehaus-gateway" \
      org.opencontainers.image.description="Microservicio kaffehaus-gateway (Spring Boot, Java ${JAVA_VERSION})" \
      org.opencontainers.image.base.name="alpine:${ALPINE_PATCH}"
ENV JAVA_HOME=/opt/java \
    PATH=/opt/java/bin:$PATH \
    LANG=C.UTF-8
RUN addgroup -S -g 10001 kaffehaus \
    && adduser -S -D -H -u 10001 -G kaffehaus -s /sbin/nologin kaffehaus
COPY --from=runtime /jre /opt/java
WORKDIR /app
COPY --from=construccion /extraido/dependencies/ ./
COPY --from=construccion /extraido/spring-boot-loader/ ./
COPY --from=construccion /extraido/snapshot-dependencies/ ./
COPY --from=construccion /extraido/application/ ./
USER 10001:10001
EXPOSE 8081
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
    CMD wget -S -q -O /dev/null http://127.0.0.1:8081/api/v1/salud 2>&1 | grep -q 'HTTP/1.1 '
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
