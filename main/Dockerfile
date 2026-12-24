FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
COPY main/pom.xml main/pom.xml
COPY stats/pom.xml stats/pom.xml
COPY stats/stats-dto/pom.xml stats/stats-dto/pom.xml
COPY stats/stats-client/pom.xml stats/stats-client/pom.xml
COPY stats/stats-server/pom.xml stats/stats-server/pom.xml

COPY main/src main/src
COPY stats/stats-dto/src stats/stats-dto/src
COPY stats/stats-client/src stats/stats-client/src

RUN mvn -B -ntp -pl main -am clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/main/target/main-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]