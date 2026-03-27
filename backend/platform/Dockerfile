FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY backend/pom.xml backend/pom.xml
COPY backend/platform/pom.xml backend/platform/pom.xml
RUN mvn -q -f backend/platform/pom.xml -DskipTests dependency:go-offline
COPY backend backend
RUN mvn -q -f backend/platform/pom.xml -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/backend/platform/target/*.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
