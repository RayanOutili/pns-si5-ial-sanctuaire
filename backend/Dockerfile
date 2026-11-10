# on construit depuis la racine du répo
# comme ça le jar embarque aussi les schémas du dossier contrats

# Étape de build : compile et package le jar avec Maven
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app/backend
COPY backend/pom.xml ./
RUN mvn -q dependency:go-offline
COPY contrats /app/backend/src/main/resources/contrats
COPY backend/src ./src
RUN mvn -q package -DskipTests -Dcontracts.dir=src/main/resources/contrats

# Image finale : seulement le JRE et le jar
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /app/backend/target/backend-*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
