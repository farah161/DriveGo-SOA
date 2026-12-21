FROM maven:3.10.2-eclipse-temurin-25-noble AS build
 WORKDIR /src
 COPY pom.xml .
 COPY contracts contracts
 COPY gateway gateway
 COPY reservation reservation
 COPY fleet fleet
 COPY payment payment
 COPY notification notification
 RUN mvn -B -pl notification -am -DskipTests package
 FROM eclipse-temurin:25-jre-jammy
 RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && useradd --system --uid 10001 app
 WORKDIR /app
 COPY --from=build /src/notification/target/notification-1.0.0.jar app.jar
 USER 10001
 ENTRYPOINT ["java","-XX:MaxRAMPercentage=70.0","-jar","/app/app.jar"]