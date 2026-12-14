FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src/main src/main
RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S barber && adduser -S -G barber barber
COPY --from=build /src/target/azaubarber-*.jar app.jar
USER barber
EXPOSE 8082
ENTRYPOINT ["java","-jar","app.jar"]
