# Build and runtime stages both use the Swiggy ECR multiarch Corretto 21 JDK
# image (Apollo-approved base). Maven is installed from the Apache archive
# (binary tarball, sha512-verified) to avoid pulling a second JDK via apt and
# to keep the toolchain on Corretto only.
FROM 157529275398.dkr.ecr.ap-southeast-1.amazonaws.com/cicd/devops-images/base:ubuntu-20-lts-corretto-21-jdk-nr-2025-06-04-v164 AS build

ENV JAVA_HOME=/usr/lib/jvm/java-21-amazon-corretto
ENV PATH="${JAVA_HOME}/bin:${PATH}"

ARG MAVEN_VERSION=3.9.9
RUN wget -q https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz -O /tmp/maven.tar.gz \
    && wget -q https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz.sha512 -O /tmp/maven.sha512 \
    && echo "$(cat /tmp/maven.sha512)  /tmp/maven.tar.gz" | sha512sum --check - \
    && tar -xzf /tmp/maven.tar.gz -C /opt \
    && ln -s /opt/apache-maven-${MAVEN_VERSION}/bin/mvn /usr/bin/mvn \
    && rm -f /tmp/maven.tar.gz /tmp/maven.sha512 \
    && mvn -version

WORKDIR /src
COPY pom.xml .
COPY gateway/pom.xml gateway/pom.xml
COPY services/tracker-api/pom.xml services/tracker-api/pom.xml
RUN mvn -q -pl services/tracker-api -am dependency:go-offline -DskipTests
COPY gateway gateway
COPY services/tracker-api services/tracker-api
RUN mvn -q -pl services/tracker-api -am package -DskipTests

FROM 157529275398.dkr.ecr.ap-southeast-1.amazonaws.com/cicd/devops-images/base:ubuntu-20-lts-corretto-21-jdk-nr-2025-06-04-v164

ENV JAVA_HOME=/usr/lib/jvm/java-21-amazon-corretto
ENV PATH="${JAVA_HOME}/bin:${PATH}"

WORKDIR /app
COPY --from=build /src/services/tracker-api/target/tracker-api-*.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
