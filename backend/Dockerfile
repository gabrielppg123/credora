FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp verify
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd -r credora && useradd -r -g credora credora
COPY --from=build /app/target/credora-1.0.0.jar app.jar
USER credora
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
