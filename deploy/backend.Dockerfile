# 后端镜像：JRE 21 运行时 + 交付版 jar
# 构建上下文 = 项目根目录（deploy/docker-compose.yml 中 context: ..）
FROM eclipse-temurin:21-jre

WORKDIR /app

# 复制已构建的 jar（deploy 脚本会先检查产物存在）
COPY backend/target/conghua-rice-backend-1.0.0.jar /app/app.jar

# 上传目录：命名卷挂在 /app/uploads；容器工作目录为 /app，
# 与应用默认值 app.upload-dir=./uploads 对齐（两种解析结果一致）
ENV APP_UPLOAD_DIR=/app/uploads
ENV TZ=Asia/Shanghai

# 时区/编码/容器内存占比（8G 以下机器也可安全运行）
ENV JAVA_TOOL_OPTIONS="-Duser.timezone=Asia/Shanghai -Dfile.encoding=UTF-8 -XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080

# 端口显式固化：防宿主/编排环境变量（SERVER__PORT 等）覆盖配置文件端口
ENTRYPOINT ["java", "-jar", "/app/app.jar", "--server.port=8080"]
