# Sistema Backend de Logística

Sistema de gestión logística basado en microservicios para el manejo de solicitudes de envío, rutas, camiones y contenedores.

## 📋 Tabla de Contenidos

- [Arquitectura](#arquitectura)
- [Tecnologías](#tecnologías)
- [Microservicios](#microservicios)
- [Requisitos Previos](#requisitos-previos)
- [Instalación y Configuración](#instalación-y-configuración)
- [Uso](#uso)
- [API Endpoints](#api-endpoints)
- [Autenticación y Seguridad](#autenticación-y-seguridad)
- [Base de Datos](#base-de-datos)
- [Docker](#docker)

---

## 🏗️ Arquitectura

El sistema está compuesto por una arquitectura de microservicios con los siguientes componentes:

```
┌─────────────┐
│   Gateway   │ :8080
└──────┬──────┘
       │
       ├──────────────┬──────────────┐
       │              │              │
┌──────▼──────┐ ┌────▼─────┐ ┌─────▼──────┐
│  Pedidos    │ │Logística │ │ Keycloak   │
│  Service    │ │ Service  │ │  (Auth)    │
│   :8082     │ │  :8081   │ │   :8180    │
└──────┬──────┘ └────┬─────┘ └────────────┘
       │              │
┌──────▼──────┐ ┌────▼─────┐ ┌─────────────┐
│ PostgreSQL  │ │PostgreSQL│ │    OSRM     │
│  Pedidos    │ │Logística │ │ (Routing)   │
│   :5432     │ │  :5433   │ │   :5000     │
└─────────────┘ └──────────┘ └─────────────┘
```

### Componentes Principales

- **Gateway**: API Gateway que centraliza y enruta las peticiones a los microservicios
- **Pedidos Service**: Gestión de solicitudes, clientes y contenedores
- **Logística Service**: Gestión de rutas, tramos, depósitos y camiones
- **Keycloak**: Servidor de autenticación y autorización OAuth2/OIDC
- **OSRM**: Motor de cálculo de rutas optimizadas
- **PostgreSQL**: Bases de datos para persistencia

---

## 💻 Tecnologías

### Backend
- **Java 21** (Pedidos y Logística)
- **Java 17** (Gateway)
- **Spring Boot 3.5.7** (Pedidos y Logística)
- **Spring Boot 3.4.1** (Gateway)
- **Spring Cloud Gateway** (API Gateway)
- **Spring Data JPA** (Persistencia)
- **Spring Security + OAuth2** (Autenticación/Autorización)
- **Maven** (Gestión de dependencias)

### Base de Datos
- **PostgreSQL 15** (Alpine)

### Seguridad
- **Keycloak 23.0** (Identity and Access Management)
- **JWT** (JSON Web Tokens)

### Documentación API
- **SpringDoc OpenAPI 3** (Swagger UI)

### Contenedorización
- **Docker** & **Docker Compose**

### Servicios Externos
- **OSRM** (Open Source Routing Machine) - Cálculo de rutas optimizadas

---

## 🔧 Microservicios

### 1. Gateway Service (Puerto 8080)

**Descripción**: API Gateway que actúa como punto de entrada único al sistema.

**Responsabilidades**:
- Enrutamiento de peticiones a microservicios
- Balanceo de carga
- Autenticación centralizada
- Rate limiting y circuit breaker

**Endpoints principales**:
- `/api/health` - Health check del gateway
- `/api/info` - Información del sistema
- `/pedidos/**` - Proxy a Pedidos Service
- `/logistica/**` - Proxy a Logística Service

---

### 2. Pedidos Service (Puerto 8082)

**Descripción**: Microservicio de gestión de solicitudes de envío, clientes y contenedores.

**Responsabilidades**:
- Gestión del ciclo de vida de solicitudes
- Gestión de contenedores
- Gestión de clientes
- Coordinación con servicio de logística para ruteo

**Entidades principales**:
- `Solicitud` - Solicitud de envío con origen/destino
- `Contenedor` - Contenedores a transportar
- `Cliente` - Clientes del sistema

**Estados de Solicitud**:
1. `BORRADOR` - Solicitud recién creada
2. `PROGRAMADA` - Con coordenadas y estimación de costos/tiempos
3. `CONFIRMADA` - Ruta asignada y confirmada
4. `EN_TRANSITO` - En proceso de entrega
5. `ENTREGADA` - Finalizada exitosamente
6. `CANCELADA` - Cancelada

**Base de datos**: PostgreSQL (PedidoDB) en puerto 5432

---

### 3. Logística Service (Puerto 8081)

**Descripción**: Microservicio de gestión de rutas, tramos, depósitos y camiones.

**Responsabilidades**:
- Cálculo de rutas optimizadas (usando OSRM)
- Gestión de tramos de viaje
- Gestión de flota de camiones
- Gestión de depósitos intermedios
- Asignación de camiones a tramos

**Entidades principales**:
- `Ruta` - Ruta completa de origen a destino
- `Tramo` - Segmento de una ruta (origen → destino o depósito)
- `Camion` - Vehículos disponibles
- `Deposito` - Puntos de parada intermedios
- `Ciudad` - Catálogo de ciudades
- `Tarifa` - Costos base de operación

**Estados de Tramo**:
1. `ESTIMADO` - Tramo planificado sin camión asignado
2. `ASIGNADO` - Camión asignado pero no iniciado
3. `EN_TRANSITO` - Tramo en ejecución
4. `FINALIZADO` - Tramo completado

**Base de datos**: PostgreSQL (logisticadb) en puerto 5433

---

## 📦 Requisitos Previos

### Software requerido:
- **Java JDK 21** (para Pedidos y Logística)
- **Java JDK 17** (para Gateway)
- **Maven 3.8+**
- **Docker Desktop** (o Docker Engine + Docker Compose)
- **PostgreSQL 15** (si se ejecuta fuera de Docker)
- **Git**

### Puertos requeridos (libres):
- `8080` - Gateway
- `8081` - Logística Service
- `8082` - Pedidos Service
- `8180` - Keycloak
- `5000` - OSRM
- `5432` - PostgreSQL Pedidos
- `5433` - PostgreSQL Logística
- `5434` - PostgreSQL Keycloak

---

## ⚙️ Instalación y Configuración

### Opción 1: Ejecución con Docker (Recomendado)

#### Paso 1: Preparar datos de OSRM

**Windows (PowerShell)**:
```powershell
cd osrm
.\setup.ps1
```

**Linux/Mac**:
```bash
cd osrm
./init-osrm.sh
```

Este script descarga y procesa el mapa de Argentina para OSRM.

#### Paso 2: Construir y levantar servicios

```bash
cd docker
docker-compose up --build
```

#### Paso 3: Verificar servicios

Espera a que todos los servicios estén activos (puede tomar 2-3 minutos):

```bash
docker-compose ps
```

Todos los servicios deben mostrar estado `healthy` o `running`.

#### Paso 4: Acceder a las aplicaciones

- **Gateway**: http://localhost:8080
- **Pedidos Swagger**: http://localhost:8082/swagger-ui.html
- **Logística Swagger**: http://localhost:8081/swagger-ui.html
- **Keycloak Admin**: http://localhost:8180 (admin/admin)

---

### Opción 2: Ejecución Local (Desarrollo)

#### Paso 1: Levantar infraestructura base

```bash
cd docker
docker-compose up postgres-pedidos postgres-logistica postgres-keycloak keycloak osrm
```

#### Paso 2: Compilar microservicios

**Pedidos**:
```bash
cd pedidos
mvnw clean install
```

**Logística**:
```bash
cd logistica
mvnw clean install
```

**Gateway**:
```bash
cd gateway
mvnw clean install
```

#### Paso 3: Ejecutar microservicios

Abrir 3 terminales diferentes:

**Terminal 1 - Pedidos**:
```bash
cd pedidos
mvnw spring-boot:run
```

**Terminal 2 - Logística**:
```bash
cd logistica
mvnw spring-boot:run
```

**Terminal 3 - Gateway**:
```bash
cd gateway
mvnw spring-boot:run
```

---

## 🚀 Uso

### 1. Autenticación

Todos los endpoints (excepto públicos) requieren autenticación OAuth2 con JWT.

#### Obtener Token de Acceso

**Endpoint**: `http://localhost:8180/realms/logistica-realm/protocol/openid-connect/token`

**Método**: POST

**Content-Type**: `application/x-www-form-urlencoded`

**Body**:
```
grant_type=password
client_id=logistica-client
username=cliente1
password=password
```

**Roles disponibles**:
- `CLIENTE` - Consulta y crea solicitudes
- `OPERADOR` - Gestión completa de solicitudes y recursos
- `TRANSPORTISTA` - Manejo de tramos y camiones

**Usuarios de prueba**:
- `cliente1` / `password` - Rol: CLIENTE
- `operador1` / `password` - Rol: OPERADOR
- `transportista1` / `password` - Rol: TRANSPORTISTA

#### Usar el Token

Incluir el token en el header de las peticiones:
```
Authorization: Bearer <access_token>
```

---

### 2. Flujo de Trabajo Típico

#### A. Crear una Solicitud (CLIENTE)

```http
POST http://localhost:8082/api/solicitudes
Authorization: Bearer <token>
Content-Type: application/json

{
  "clienteId": 1,
  "contenedorId": 1,
  "origenDireccion": "Córdoba, Argentina",
  "destinoDireccion": "Rosario, Argentina"
}
```

#### B. Programar Solicitud (CLIENTE/OPERADOR)

```http
PUT http://localhost:8082/api/solicitudes/1/programacion
Authorization: Bearer <token>
Content-Type: application/json

{
  "origenLatitud": -31.4135,
  "origenLongitud": -64.18105,
  "destinoLatitud": -32.9471,
  "destinoLongitud": -60.6985
}
```

#### C. Obtener Opciones de Ruta (CLIENTE/OPERADOR)

```http
GET http://localhost:8082/api/solicitudes/1/rutas-tentativas
Authorization: Bearer <token>
```

Respuesta incluye:
- Ruta directa
- Rutas con depósitos intermedios
- Costos y tiempos estimados para cada opción

#### D. Asignar Ruta (OPERADOR)

```http
PUT http://localhost:8082/api/solicitudes/1/asignacion-ruta
Authorization: Bearer <token>
Content-Type: application/json

{
  "depositosIntermedios": []
}
```

O con depósito intermedio:
```json
{
  "depositosIntermedios": [50]
}
```

#### E. Asignar Camión a Tramo (OPERADOR)

```http
POST http://localhost:8081/api/tramos/1/asignacion-camion/1
Authorization: Bearer <token>
```

#### F. Iniciar Tramo (TRANSPORTISTA)

```http
POST http://localhost:8081/api/tramos/1/inicio
Authorization: Bearer <token>
```

#### G. Finalizar Tramo (TRANSPORTISTA)

```http
POST http://localhost:8081/api/tramos/1/finalizacion
Authorization: Bearer <token>
```

El sistema automáticamente actualiza el estado de la solicitud cuando todos los tramos finalizan.

---

## 📚 API Endpoints

### Pedidos Service

#### Solicitudes
- `GET /api/solicitudes` - Listar solicitudes
- `GET /api/solicitudes/{id}` - Obtener solicitud por ID
- `GET /api/solicitudes/{id}/estado-consulta` - Consultar estado
- `POST /api/solicitudes` - Crear solicitud
- `PUT /api/solicitudes/{id}/programacion` - Programar solicitud
- `PUT /api/solicitudes/{id}/asignacion-ruta` - Asignar ruta
- `GET /api/solicitudes/{id}/rutas-tentativas` - Opciones de ruta
- `GET /api/solicitudes/seguimiento/{numeroSolicitud}` - Seguimiento

#### Contenedores
- `GET /api/contenedores` - Listar contenedores
- `GET /api/contenedores/{id}` - Obtener contenedor
- `GET /api/contenedores/{id}/estado-consulta` - Consultar estado
- `POST /api/contenedores` - Crear contenedor
- `GET /api/contenedores/estado/{identificacionUnica}` - Estado por identificación
- `GET /api/contenedores/pendientes` - Contenedores pendientes

#### Clientes
- `GET /api/clientes` - Listar clientes
- `GET /api/clientes/{id}` - Obtener cliente
- `POST /api/clientes` - Crear cliente
- `GET /api/clientes/dni/{dni}` - Buscar por DNI

---

### Logística Service

#### Rutas
- `GET /api/rutas` - Listar rutas / Obtener estimación
- `GET /api/rutas/{id}` - Obtener ruta por ID
- `GET /api/rutas/opciones-estrategicas` - Opciones estratégicas
- `POST /api/rutas/creacion-con-depositos` - Crear ruta con depósitos (INTERNO)
- `DELETE /api/rutas/solicitud/{solicitudId}` - Eliminar rutas (DESARROLLO)

#### Tramos
- `GET /api/tramos` - Listar tramos
- `GET /api/tramos/{id}` - Obtener tramo
- `GET /api/tramos/estado/{estado}` - Filtrar por estado
- `GET /api/tramos/camion/{camionId}` - Tramos de un camión
- `POST /api/tramos/{tramoId}/asignacion-camion/{camionId}` - Asignar camión
- `POST /api/tramos/{tramoId}/inicio` - Iniciar tramo
- `POST /api/tramos/{tramoId}/finalizacion` - Finalizar tramo

#### Camiones
- `GET /api/camiones` - Listar camiones
- `GET /api/camiones/{id}` - Obtener camión
- `POST /api/camiones` - Crear camión
- `PUT /api/camiones/{id}` - Actualizar camión
- `DELETE /api/camiones/{id}` - Eliminar camión
- `POST /api/camiones/{id}/validacion-capacidad` - Validar capacidad

#### Depósitos
- `GET /api/depositos` - Listar depósitos
- `GET /api/depositos/{id}` - Obtener depósito
- `POST /api/depositos` - Crear depósito
- `PUT /api/depositos/{id}` - Actualizar depósito
- `DELETE /api/depositos/{id}` - Eliminar depósito

#### Ciudades
- `GET /api/ciudades` - Listar ciudades
- `GET /api/ciudades/{id}` - Obtener ciudad
- `GET /api/ciudades/nombre/{nombre}` - Buscar por nombre
- `POST /api/ciudades` - Crear ciudad
- `PUT /api/ciudades/{id}` - Actualizar ciudad
- `DELETE /api/ciudades/{id}` - Eliminar ciudad

#### Tarifas
- `GET /api/tarifas` - Listar tarifas
- `GET /api/tarifas/{id}` - Obtener tarifa
- `POST /api/tarifas` - Crear tarifa
- `PUT /api/tarifas/{id}` - Actualizar tarifa
- `DELETE /api/tarifas/{id}` - Eliminar tarifa

#### Geocoding
- `GET /api/geocoding/direccion` - Geocodificar dirección

---

## 🔐 Autenticación y Seguridad

### Keycloak Configuration

**Realm**: `logistica-realm`

**Client ID**: `logistica-client`

**Roles**:
- `CLIENTE` - Puede crear y consultar solicitudes propias
- `OPERADOR` - Gestión completa del sistema
- `TRANSPORTISTA` - Gestión de tramos y operaciones de transporte

### Matriz de Permisos

| Endpoint | CLIENTE | OPERADOR | TRANSPORTISTA |
|----------|---------|----------|---------------|
| Ver solicitudes | ✅ Propias | ✅ Todas | ❌ |
| Crear solicitud | ✅ | ✅ | ❌ |
| Programar solicitud | ✅ | ✅ | ❌ |
| Asignar ruta | ❌ | ✅ | ❌ |
| Ver contenedores | ✅ | ✅ | ❌ |
| Gestionar camiones | ❌ | ✅ | ❌ |
| Ver tramos | ❌ | ✅ | ✅ |
| Asignar camión | ❌ | ✅ | ❌ |
| Iniciar/Finalizar tramo | ❌ | ❌ | ✅ |

### Endpoints Públicos (Sin autenticación)

**Pedidos**:
- Endpoints internos de comunicación entre microservicios
- `/api/solicitudes/*/estado` (PUT)
- `/api/solicitudes/*/finalizacion` (PUT)
- `/api/contenedores/*/estado` (PUT)

**Logística**:
- `/api/geocoding/**`
- `/api/ciudades/**` (GET)
- `/api/rutas` (GET con parámetros)
- `/api/rutas/opciones-estrategicas`
- `/api/rutas/creacion-con-depositos` (POST)

---

## 🗄️ Base de Datos

### PedidoDB (Pedidos Service)

**Tablas**:
- `clientes` - Información de clientes
- `contenedores` - Catálogo de contenedores
- `solicitudes` - Solicitudes de envío

**Inicialización**: 
- Script SQL: `pedidos/src/main/resources/db/data.sql`
- Datos de prueba precargados

### logisticadb (Logística Service)

**Tablas**:
- `ciudades` - Catálogo de ciudades argentinas
- `depositos` - Depósitos intermedios
- `camiones` - Flota de vehículos
- `tarifas` - Tarifas base de operación
- `rutas` - Rutas planificadas
- `tramos` - Segmentos de rutas

**Inicialización**:
- Scripts SQL en `logistica/src/main/resources/`
  - `data-ciudades.sql` - 100+ ciudades argentinas
  - `data-depositos.sql` - Depósitos precargados
  - `db/data.sql` - Datos maestros

---

## 🐳 Docker

### Servicios en Docker Compose

```yaml
services:
  # Bases de datos
  - postgres-pedidos (PostgreSQL 15)
  - postgres-logistica (PostgreSQL 15)
  - postgres-keycloak (PostgreSQL 15)
  
  # Autenticación
  - keycloak (Keycloak 23.0)
  
  # Servicios externos
  - osrm (OSRM Backend)
  
  # Microservicios
  - pedidos-service
  - logistica-service
  - gateway
```

### Comandos útiles

**Levantar todos los servicios**:
```bash
docker-compose up -d
```

**Levantar con rebuild**:
```bash
docker-compose up --build
```

**Ver logs**:
```bash
docker-compose logs -f [servicio]
```

**Detener servicios**:
```bash
docker-compose down
```

**Detener y eliminar volúmenes**:
```bash
docker-compose down -v
```

**Ver estado de servicios**:
```bash
docker-compose ps
```

**Reiniciar un servicio específico**:
```bash
docker-compose restart pedidos-service
```

### Volúmenes Persistentes

- `postgres-pedidos-data` - Datos de PedidoDB
- `postgres-logistica-data` - Datos de logisticadb
- `postgres-keycloak-data` - Datos de Keycloak
- `osrm-data` - Mapas procesados de OSRM

---

## 🧪 Testing

### Swagger UI

Cada microservicio expone su documentación OpenAPI:

- **Pedidos**: http://localhost:8082/swagger-ui.html
- **Logística**: http://localhost:8081/swagger-ui.html

Permite:
- Explorar endpoints disponibles
- Probar requests directamente
- Ver modelos de datos
- Autenticar con JWT

### Postman Collection

Importar colección de Postman (si está disponible) para testing automatizado.

---

## 🔍 Troubleshooting

### Problema: Servicios no inician

**Solución**: Verificar que todos los puertos estén libres
```bash
netstat -ano | findstr "8080 8081 8082 8180 5000 5432 5433 5434"
```

### Problema: OSRM no funciona

**Solución**: 
1. Verificar que los datos estén procesados en `osrm-data/`
2. Ejecutar el script de setup:
```powershell
cd osrm
.\setup.ps1
```

### Problema: Keycloak no está listo

**Solución**: Keycloak tarda ~90 segundos en iniciar. Esperar a que el healthcheck esté OK:
```bash
docker-compose ps keycloak
```

### Problema: Base de datos no conecta

**Solución**: Verificar que PostgreSQL esté healthy:
```bash
docker-compose ps postgres-pedidos
docker-compose ps postgres-logistica
```

### Problema: Error de autenticación

**Solución**:
1. Verificar que Keycloak esté activo
2. Comprobar que el token no haya expirado
3. Verificar que el usuario tenga los roles correctos
4. Revisar URLs de issuer en `application.properties`

---

## 📞 Contacto y Soporte

Para reportar problemas o contribuir al proyecto, contactar al equipo de desarrollo.

---

## 📄 Licencia

Este proyecto es parte del Trabajo Práctico Integrador de Backend de Aplicaciones - UTN FRC.

---

## 🎯 Próximas Mejoras

- [ ] Implementar circuit breaker en Gateway
- [ ] Agregar métricas con Prometheus/Grafana
- [ ] Implementar trazabilidad distribuida con Zipkin
- [ ] Agregar caché con Redis
- [ ] Implementar WebSockets para tracking en tiempo real
- [ ] Agregar notificaciones por email/SMS
- [ ] Implementar versionado de API
- [ ] Mejorar testing con Testcontainers

---

**Última actualización**: 11 de diciembre de 2025
