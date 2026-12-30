# 联盟订单同步：Maven 构建 → JRE 21 运行
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
# curl 用于容器健康检查（actuator/health）
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /build/target/yaya-affiliate-sync-*.jar app.jar
ENV TZ=Asia/Shanghai
EXPOSE 18091
ENTRYPOINT ["java", "-jar", "/app/app.jar"]