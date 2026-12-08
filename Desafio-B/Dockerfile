# Imagen única del portal: compila la SPA y el backend, y ejecuta con un usuario sin privilegios.

FROM maven:3.9.16-eclipse-temurin-17 AS construccion
WORKDIR /fuente
COPY backend/pom.xml backend/pom.xml
COPY frontend/package.json frontend/package-lock.json frontend/
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -f backend/pom.xml -DskipFrontend=true dependency:go-offline
COPY backend backend
COPY frontend frontend
RUN --mount=type=cache,target=/root/.m2 mvn -B -f backend/pom.xml -DskipTests -DskipFrontendTests=true -DnpmInstalar=ci package

FROM eclipse-temurin:17.0.21.1_2-jre
RUN useradd --system --uid 10001 --no-create-home portal \
    && mkdir -p /datos/anexos \
    && chown -R portal /datos
WORKDIR /app
COPY --from=construccion /fuente/backend/target/portal-tramites-*.jar /app/portal-tramites.jar
USER portal
ENV PORTAL_ANEXOS_DIR=/datos/anexos
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/portal-tramites.jar"]