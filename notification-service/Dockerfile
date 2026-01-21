#stage 1 - Build with Maven
FROM maven:3.9-eclipse-temurin-17-alpine AS maven-build

# Build and install common-lib dependency first
WORKDIR /common-lib
COPY common-lib/pom.xml ./
COPY common-lib/common-api ./common-api
RUN mvn clean install -DskipTests

# 2️⃣ Build & install user-manager
WORKDIR /user-manager
COPY user-manager/pom.xml .
COPY user-manager/src ./src
RUN mvn clean install -DskipTests

# Now build the main application
WORKDIR /app
COPY notification-service/pom.xml .

# Copy source code and build
COPY notification-service/src ./src
RUN mvn clean package -DskipTests

#stage 2 - Extract JAR layers
FROM eclipse-temurin:17-jdk-alpine AS build

WORKDIR /app

# Copy JAR from maven build stage
COPY --from=maven-build /app/target/*.jar app.jar

# Unpackage jar file
RUN mkdir -p target/dependency && (cd target/dependency; jar -xf /app/app.jar)

#stage 3 - Final runtime image
FROM eclipse-temurin:17-jre-alpine

# Add Maintainer Info
LABEL maintainer="VTI Team"
LABEL service="notification-service"
LABEL version="1.0"

# Add volume pointing to /tmp
VOLUME /tmp

# Copy unpackaged application to new container
ARG DEPENDENCY=/app/target/dependency
COPY --from=build ${DEPENDENCY}/BOOT-INF/lib /app/lib
COPY --from=build ${DEPENDENCY}/META-INF /app/META-INF
COPY --from=build ${DEPENDENCY}/BOOT-INF/classes /app

# Expose port
EXPOSE 8003

# Execute the application
ENTRYPOINT ["java","-cp","app:app/lib/*","org.vti.dtn2504.notificationservice.NotificationServiceApplication"]