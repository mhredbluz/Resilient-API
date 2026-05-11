FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml /app/pom.xml
COPY main-api/pom.xml /app/main-api/pom.xml
COPY external-service-fake/pom.xml /app/external-service-fake/pom.xml
RUN mvn -q -pl main-api -am dependency:go-offline

COPY . /app
RUN mvn -q -pl main-api -am clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/main-api/target/main-api-1.0.0-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java","-jar","/app/app.jar"]
