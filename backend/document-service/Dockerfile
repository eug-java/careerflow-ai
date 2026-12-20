FROM maven:3.9.16-eclipse-temurin-25 AS build

WORKDIR /app

COPY . .

RUN mvn -B -ntp -f backend/pom.xml clean package -Dmaven.test.skip=true -pl :document-service -am

FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/backend/document-service/target/document-service-*-exec.jar app.jar

EXPOSE 8085

ENTRYPOINT ["java", "-jar", "app.jar"]
