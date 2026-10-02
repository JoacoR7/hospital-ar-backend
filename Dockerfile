FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 hospitalar
WORKDIR /app
COPY --from=build /app/target/hospital-ar-backend-*.jar app.jar
USER hospitalar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
