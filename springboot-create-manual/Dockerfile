# ============================================================
#  多阶段构建：构建阶段用 Maven + JDK 17，运行阶段只保留 JRE
#  产物镜像约 250MB，构建产物不进入运行时镜像
# ============================================================
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# 先拷 pom 并预热依赖，源码变更时可复用依赖层缓存
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------- 运行阶段 ----------
FROM eclipse-temurin:17-jre
WORKDIR /app

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms256m -Xmx512m"

# 上传目录（报告附件、公章图片）
RUN mkdir -p /app/uploads/reports /app/uploads/seal

COPY --from=build /build/target/*.jar /app/app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Duser.timezone=Asia/Shanghai -jar /app/app.jar"]
