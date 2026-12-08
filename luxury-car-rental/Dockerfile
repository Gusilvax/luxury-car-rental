FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp clean package

FROM eclipse-temurin:17-jre-alpine AS runtime
RUN addgroup -S -g 10001 luxury \
    && adduser -S -D -H -u 10001 -G luxury luxury
WORKDIR /app
COPY --from=build --chown=root:root /build/target/luxury-car-rental.jar /app/app.jar
RUN chmod 0444 /app/app.jar
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -Djava.awt.headless=true"
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

# docker build -t luxury-cars .
# docker run --rm -p 8080:8080 --read-only --tmpfs /tmp:rw,noexec,nosuid,size=128m \
#   --cap-drop=ALL --security-opt=no-new-privileges luxury-cars
# H2 em memoria, sem credenciais ou ferramentas de build na imagem final.
