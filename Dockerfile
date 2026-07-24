# Stage 1: Build y descarga de dependencias con caché
FROM maven:3.9.8-eclipse-temurin-21 AS builder
WORKDIR /app

# Copiar solo el POM para descargar dependencias y cachear este paso en Docker
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copiar el código fuente y compilar el JAR
COPY src ./src
RUN mvn package -DskipTests

# Stage 2: Imagen de ejecución ligera y segura
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Seguridad: Evitar ejecutar la aplicación como root
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Copiar el artefacto final de la etapa anterior
COPY --from=builder /app/target/*.jar app.jar

# Configurar variables de JVM para reconocimiento de recursos en Docker y exponer puerto
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+UseG1GC"
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
