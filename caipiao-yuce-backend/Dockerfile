FROM gradle:8.5-jdk17 AS builder
WORKDIR /workspace

COPY build.gradle settings.gradle gradle.properties ./

# 直接使用镜像内置的 Gradle 8.5，避免从 services.gradle.org 下载 wrapper 发行包；
# 通过 BuildKit 缓存挂载复用 /root/.gradle，避免每次构建重复下载依赖；
# 预热失败直接中断，不再用 || true 吞掉错误导致后续步骤重新下载
RUN --mount=type=cache,target=/root/.gradle \
    gradle --no-daemon --console=plain dependencies

COPY src src
RUN --mount=type=cache,target=/root/.gradle \
    gradle --no-daemon --console=plain bootJar \
    && find build/libs -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' -exec cp {} /workspace/app.jar \;

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S app && adduser -S app -G app

COPY --from=builder /workspace/app.jar app.jar

USER app
EXPOSE 3401
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
