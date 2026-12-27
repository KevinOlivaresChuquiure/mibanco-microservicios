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

# Agente de Application Insights
ARG AI_AGENT_VERSION=3.7.5
ADD --chown=spring:spring \
    https://github.com/microsoft/ApplicationInsights-Java/releases/download/${AI_AGENT_VERSION}/applicationinsights-agent-${AI_AGENT_VERSION}.jar \
    /app/applicationinsights-agent.jar

USER spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-javaagent:/app/applicationinsights-agent.jar", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]