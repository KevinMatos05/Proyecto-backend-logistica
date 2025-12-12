# Etapa 1: Build
FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

# Copiar pom.xml y descargar dependencias
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copiar código fuente y compilar
COPY src ./src
RUN mvn clean package -DskipTests

# Etapa 2: Runtime
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copiar JAR desde la etapa de build
COPY --from=build /app/target/*.jar app.jar

# Exponer puerto
EXPOSE 8080

# Variables de entorno con valores por defecto
ENV MICROSERVICES_PEDIDOS_URL=http://pedidos-service:8082
ENV MICROSERVICES_LOGISTICA_URL=http://logistica-service:8081
ENV LANG=C.UTF-8

# Comando de inicio
ENTRYPOINT ["java", "-Dfile.encoding=UTF-8", "-jar", "app.jar"]
