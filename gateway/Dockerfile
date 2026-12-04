FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY gateway/pom.xml gateway/pom.xml
COPY services/tracker-api/pom.xml services/tracker-api/pom.xml
RUN mvn -q -pl gateway -am dependency:go-offline -DskipTests
COPY gateway gateway
RUN mvn -q -pl gateway package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /src/gateway/target/api-gateway-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]