# Imagem da API (Java 25 / Spring Boot). Usada pelo docker-compose.prod.yml e pelo Railway.

FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B -q -Dmaven.test.skip=true package && \
    cp "$(find target -maxdepth 1 -name '*.jar' ! -name 'original-*' | head -n 1)" /app/application.jar

FROM eclipse-temurin:25-jre
WORKDIR /app

RUN useradd --system --no-create-home --shell /usr/sbin/nologin fiscal && \
    install -d -o fiscal -g fiscal -m 700 /data/storage

COPY --from=build /app/application.jar app.jar
COPY --chmod=755 docker-entrypoint.sh /docker-entrypoint.sh

USER fiscal

ENV SPRING_PROFILES_ACTIVE=homolog,railway

EXPOSE 8081

ENTRYPOINT ["/docker-entrypoint.sh"]
