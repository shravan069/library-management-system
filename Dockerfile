# ---- build stage: compile the Spring Boot jar ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp -DskipTests package

# ---- runtime stage: small JRE image, tuned for a 512 MB free instance ----
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
ENV PORT=8080 \
    SPRING_H2_CONSOLE_ENABLED=false \
    JAVA_OPTS="-Xmx256m -XX:MaxMetaspaceSize=112m -XX:ReservedCodeCacheSize=48m -Xss512k -XX:+UseSerialGC -Djava.security.egd=file:/dev/./urandom"
COPY --from=build /build/target/library-management-system-1.0.0.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
