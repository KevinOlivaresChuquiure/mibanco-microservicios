# ===== Etapa 1: CONSTRUIR (tiene el JDK y Maven) =====
FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /app

# Primero solo lo necesario para descargar las dependencias
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Después el código fuente, y se compila
COPY src src
RUN ./mvnw package -DskipTests -B

# ===== Etapa 2: EJECUTAR (solo el JRE y el .jar) =====
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# No ejecutar como root (seguridad)
RUN groupadd --system spring && useradd --system --gid spring spring
USER spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]