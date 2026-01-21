FROM maven:3.9-eclipse-temurin-17-alpine AS maven-build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app

COPY --from=maven-build /app/target/*.jar app.jar
RUN mkdir -p target/dependency && cd target/dependency && jar -xf /app/app.jar

FROM eclipse-temurin:17-jre-alpine
LABEL maintainer="VTI Team"
LABEL service="discovery-service"
LABEL version="1.0"

VOLUME /tmp
ARG DEPENDENCY=/app/target/dependency
COPY --from=build ${DEPENDENCY}/BOOT-INF/lib /app/lib
COPY --from=build ${DEPENDENCY}/META-INF /app/META-INF
COPY --from=build ${DEPENDENCY}/BOOT-INF/classes /app

EXPOSE 8761
ENTRYPOINT ["java","-cp","app:app/lib/*","org.vti.dtn2504.discoveryservice.DiscoveryServiceApplication"]
