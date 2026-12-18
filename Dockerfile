# Stage 1: Build the application
FROM eclipse-temurin:21-jdk-jammy AS builder

WORKDIR /workspace

COPY gradlew build.gradle settings.gradle ./
COPY gradle ./gradle

RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

RUN printf '%s\n' \
    'gradle.projectsEvaluated { g ->' \
    '    g.rootProject.tasks.register("resolveProductionDependencies") {' \
    '        doLast {' \
    '            g.rootProject.configurations.compileClasspath.resolve()' \
    '            g.rootProject.configurations.runtimeClasspath.resolve()' \
    '        }' \
    '    }' \
    '}' > /tmp/resolve-dependencies.gradle \
    && ./gradlew --no-daemon \
        -I /tmp/resolve-dependencies.gradle \
        resolveProductionDependencies

COPY src ./src

RUN ./gradlew --no-daemon installDist -x test

# Stage 2: Run the application
FROM eclipse-temurin:21-jre-jammy AS runtime

RUN groupadd --gid 10001 library \
    && useradd --uid 10001 \
        --gid library \
        --no-create-home \
        --shell /usr/sbin/nologin \
        library \
    && mkdir -p /app /data \
    && chown library:library /app /data

WORKDIR /app

COPY --from=builder --chown=library:library \
    /workspace/build/install/library/ /app/

ENV DB_PATH=/data/database.db \
    GRPC_BIND_HOST=0.0.0.0

EXPOSE 7070 50051

USER library

CMD ["/app/bin/library"]
