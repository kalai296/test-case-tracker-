FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY gateway/pom.xml gateway/pom.xml
COPY services/tracker-api/pom.xml services/tracker-api/pom.xml
RUN mvn -q -pl services/tracker-api -am dependency:go-offline -DskipTests
COPY services/tracker-api services/tracker-api
RUN mvn -q -pl services/tracker-api package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /src/services/tracker-api/target/tracker-api-*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]