# syntax=docker/dockerfile:1

# Builds the API from its own repository, without changing it.
FROM maven:3.9.14-eclipse-temurin-21 AS build
ARG API_REF=main
WORKDIR /api
ADD https://github.com/roland-teye/selassies-table.git#${API_REF} .
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
COPY --from=build /api/target/*.jar /app.jar
EXPOSE 8080
CMD ["java", "-jar", "/app.jar"]