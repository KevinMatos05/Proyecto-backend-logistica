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
EXPOSE 8081

# Variables de entorno con valores por defecto
ENV SPRING_DATASOURCE_URL=jdbc:postgresql://postgres-logistica:5432/logisticadb
ENV SPRING_DATASOURCE_USERNAME=postgres
ENV SPRING_DATASOURCE_PASSWORD=postgres
ENV PEDIDOS_SERVICE_URL=http://pedidos-service:8082
ENV OSRM_SERVICE_URL=http://osrm:5000
ENV LANG=C.UTF-8

# Comando de inicio
ENTRYPOINT ["java", "-Dfile.encoding=UTF-8", "-jar", "app.jar"]
