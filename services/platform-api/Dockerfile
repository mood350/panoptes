# Image de développement local de l'application principale. Images épinglées par digest.
FROM eclipse-temurin:25.0.5.1_2-jdk-noble@sha256:e1a6ad3d4280bd8c0e501c240b51c85534caf2322a2ae9156fc64ed263f3892f AS build
# unzip : sans lui, mvnw télécharge l'archive .tar.gz, dont l'empreinte diffère de celle épinglée.
RUN apt-get update && apt-get install -y --no-install-recommends unzip && rm -rf /var/lib/apt/lists/*
WORKDIR /src
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B -ntp dependency:go-offline
COPY src/ src/
# Les tests tournent en CI et via ./mvnw verify ; l'image ne les relance pas.
RUN ./mvnw -B -ntp -DskipTests package && cp target/platform-api-*.jar /app.jar

FROM eclipse-temurin:25.0.5.1_2-jre-noble@sha256:22979b66470fe2b26bfe2716793388ddcc131cc6965772f1d0383c8154138fdd
RUN groupadd --system app && useradd --system --gid app --no-create-home app
COPY --from=build /app.jar /app/app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
