FROM maven:3.9.16-eclipse-temurin-25 AS build

WORKDIR /app

COPY . .

RUN mvn -B -ntp -f backend/pom.xml clean package -DskipTests -pl :ai-generation-service -am

FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/backend/ai-generation-service/target/*-exec.jar app.jar

EXPOSE 8084

ENTRYPOINT ["java", "-jar", "app.jar"]
