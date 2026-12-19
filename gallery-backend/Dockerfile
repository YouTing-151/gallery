# ============================================================
# Gallery 后端镜像：多阶段构建（Maven 编译 -> JRE 运行）
# 构建：docker build -t gallery-backend:latest .
# ============================================================

# 1. 构建阶段：拉依赖 + 打包（跳过测试，测试在 CI/本机跑）
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# 2. 运行阶段：只保留 JRE 与 jar，镜像更小
FROM eclipse-temurin:17-jre
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms256m -Xmx512m"

WORKDIR /app
# 非 root 运行；上传目录与演示图片预先准备好并授权
COPY uploads/seed /app/uploads/seed
RUN groupadd -r gallery && useradd -r -g gallery gallery \
    && mkdir -p /app/uploads && chown -R gallery:gallery /app

COPY --from=build /build/target/gallery-backend-0.0.1-SNAPSHOT.jar /app/app.jar
USER gallery

EXPOSE 8080
# 健康检查走 /api/health（该接口已在 Security 白名单里放行）
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080 && printf "GET /api/health HTTP/1.0\r\n\r\n" >&3 && head -n 1 <&3 | grep -q "200"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
