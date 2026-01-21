# ===== Stage 1: Build =====
FROM maven:3.9-eclipse-temurin-17-alpine AS maven-build
WORKDIR /app

COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# ===== Stage 2: Extract (PHẢI LÀ JDK) =====
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app

COPY --from=maven-build /app/target/*.jar app.jar
RUN mkdir -p target/dependency && cd target/dependency && jar -xf /app/app.jar

# ===== Stage 3: Runtime =====
FROM eclipse-temurin:17-jre-alpine
LABEL maintainer="VTI Team"
VOLUME /tmp

ARG DEPENDENCY=/app/target/dependency
COPY --from=build ${DEPENDENCY}/BOOT-INF/lib /app/lib
COPY --from=build ${DEPENDENCY}/META-INF /app/META-INF
COPY --from=build ${DEPENDENCY}/BOOT-INF/classes /app

ENTRYPOINT ["java","-cp","app:app/lib/*","org.vti.dtn2504.apigateway.ApiGatewayApplication"]
