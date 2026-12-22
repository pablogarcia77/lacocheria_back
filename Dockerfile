FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 10001 --home-dir /app cocheria && mkdir /app/data && chown cocheria:cocheria /app/data
COPY --from=build /app/target/lacocheria-back-*.jar /app/app.jar
USER cocheria
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
