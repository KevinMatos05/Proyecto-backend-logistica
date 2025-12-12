package ar.edu.utn.frc.logistica.clients;

import ar.edu.utn.frc.logistica.dtos.ContenedorExternoDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Cliente REST para comunicación con el microservicio de Pedidos
 */
@Slf4j
@Component
public class PedidosClient {

    private final WebClient webClient;
    
    @Value("${pedidos.service.url:http://localhost:8082}")
    private String pedidosServiceUrl;

    public PedidosClient(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Obtiene información de un contenedor desde el microservicio de pedidos
     * @param contenedorId ID del contenedor
     * @return ContenedorExternoDTO con la información del contenedor
     */
    public ContenedorExternoDTO obtenerContenedor(Long contenedorId) {
        log.info("Consultando contenedor {} en microservicio de pedidos", contenedorId);
        
        try {
            return webClient.get()
                    .uri(pedidosServiceUrl + "/api/contenedores/{id}", contenedorId)
                    .retrieve()
                    .bodyToMono(ContenedorExternoDTO.class)
                    .timeout(Duration.ofSeconds(5))
                    .block();
        } catch (Exception e) {
            log.error("Error al consultar contenedor {}: {}", contenedorId, e.getMessage());
            throw new RuntimeException("No se pudo obtener información del contenedor con ID: " + contenedorId, e);
        }
    }

    /**
     * Verifica si un contenedor existe en el microservicio de pedidos
     * @param contenedorId ID del contenedor
     * @return true si existe, false en caso contrario
     */
    public boolean existeContenedor(Long contenedorId) {
        log.info("Verificando existencia de contenedor {} en microservicio de pedidos", contenedorId);
        
        try {
            return webClient.get()
                    .uri(pedidosServiceUrl + "/api/contenedores/{id}", contenedorId)
                    .retrieve()
                    .toBodilessEntity()
                    .map(response -> response.getStatusCode().is2xxSuccessful())
                    .timeout(Duration.ofSeconds(3))
                    .onErrorReturn(false)
                    .block();
        } catch (Exception e) {
            log.warn("Error al verificar existencia de contenedor {}: {}", contenedorId, e.getMessage());
            return false;
        }
    }

    /**
     * Obtiene información completa de una solicitud desde el microservicio de pedidos
     * @param solicitudId ID de la solicitud
     * @return Mapa con información de la solicitud incluyendo estado
     */
    @SuppressWarnings("unchecked")
    public java.util.Map<String, Object> obtenerSolicitud(Long solicitudId) {
        log.info("Consultando solicitud {} en microservicio de pedidos", solicitudId);
        
        try {
            return webClient.get()
                    .uri(pedidosServiceUrl + "/api/solicitudes/{id}", solicitudId)
                    .retrieve()
                    .bodyToMono(java.util.Map.class)
                    .timeout(Duration.ofSeconds(5))
                    .block();
        } catch (Exception e) {
            log.error("Error al consultar solicitud {}: {}", solicitudId, e.getMessage());
            throw new RuntimeException("No se pudo obtener información de la solicitud con ID: " + solicitudId, e);
        }
    }

    /**
     * Actualiza el estado de una solicitud en el microservicio de pedidos
     * @param solicitudId ID de la solicitud
     * @param nuevoEstado Nuevo estado a asignar (BORRADOR, PROGRAMADA, EN_TRANSITO, ENTREGADA)
     */
    public void actualizarEstadoSolicitud(Long solicitudId, String nuevoEstado) {
        try {
            log.info("Actualizando estado de solicitud {} a {} en pedidos-service", solicitudId, nuevoEstado);
            
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("estado", nuevoEstado);
            
            // Obtener token JWT del contexto de seguridad
            String token = null;
            try {
                Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
                token = jwt.getTokenValue();
            } catch (Exception e) {
                log.warn("No se pudo obtener token JWT: {}", e.getMessage());
            }
            
            var requestSpec = webClient.put()
                    .uri(pedidosServiceUrl + "/api/solicitudes/{id}/estado", solicitudId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(BodyInserters.fromValue(requestBody));
            
            // Agregar token si está disponible
            if (token != null) {
                final String bearerToken = token;
                requestSpec = requestSpec.header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);
            }
            
            requestSpec.retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(5))
                    .block();
            
            log.info("Solicitud {} actualizada a estado {} exitosamente en pedidos-service", solicitudId, nuevoEstado);
            
        } catch (Exception e) {
            log.error("Error al actualizar estado de solicitud {} a {}: {}", 
                solicitudId, nuevoEstado, e.getMessage(), e);
            throw new RuntimeException("No se pudo actualizar el estado de la solicitud con ID: " + solicitudId, e);
        }
    }

    /**
     * Notifica al pedidos-service que una solicitud ha iniciado su viaje
     * Cambia el estado de la solicitud a EN_TRANSITO
     * 
     * @param solicitudId ID de la solicitud en pedidos-service
     */
    public void notificarInicioSolicitud(Long solicitudId) {
        try {
            log.info("Notificando inicio de solicitud {} a pedidos-service (cambio a EN_TRANSITO)", solicitudId);
            
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("estado", "EN_TRANSITO");
            
            // Obtener token JWT del contexto de seguridad
            String token = null;
            try {
                Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
                token = jwt.getTokenValue();
            } catch (Exception e) {
                log.warn("No se pudo obtener token JWT: {}", e.getMessage());
            }
            
            var requestSpec = webClient.put()
                    .uri(pedidosServiceUrl + "/api/solicitudes/{id}/estado", solicitudId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(BodyInserters.fromValue(requestBody));
            
            // Agregar token si está disponible
            if (token != null) {
                final String bearerToken = token;
                requestSpec = requestSpec.header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);
            }
            
            requestSpec.retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(5))
                    .block();
            
            log.info("Solicitud {} cambiada a EN_TRANSITO exitosamente en pedidos-service", solicitudId);
            
        } catch (Exception e) {
            log.error("Error al notificar inicio de solicitud {} a pedidos-service: {}", 
                solicitudId, e.getMessage(), e);
            // No lanzamos excepción para no afectar el flujo de inicio del tramo
        }
    }
    
    /**
     * Notifica al pedidos-service que una solicitud ha sido finalizada
     * 
     * @param solicitudId ID de la solicitud en pedidos-service
     * @param costoFinal Costo real calculado después de finalizar el tramo
     * @param tiempoReal Tiempo real en horas que tomó el viaje
     */
    public void notificarFinalizacionSolicitud(Long solicitudId, Double costoFinal, Double tiempoReal) {
        try {
            log.info("Notificando finalización de solicitud {} a pedidos-service", solicitudId);
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("costoFinal", costoFinal);
            requestBody.put("tiempoReal", tiempoReal);
            requestBody.put("estado", "ENTREGADA");
            
            // Obtener token JWT del contexto de seguridad
            String token = null;
            try {
                Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
                token = jwt.getTokenValue();
            } catch (Exception e) {
                log.warn("No se pudo obtener token JWT: {}", e.getMessage());
            }
            
            var requestSpec = webClient.put()
                    .uri(pedidosServiceUrl + "/api/solicitudes/{id}/finalizacion", solicitudId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(BodyInserters.fromValue(requestBody));
            
            // Agregar token si está disponible
            if (token != null) {
                final String bearerToken = token;
                requestSpec = requestSpec.header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);
            }
            
            requestSpec.retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(5))
                    .block();
            
            log.info("Solicitud {} finalizada exitosamente en pedidos-service", solicitudId);
            
        } catch (Exception e) {
            log.error("Error al notificar finalización de solicitud {} a pedidos-service: {}", 
                solicitudId, e.getMessage(), e);
            // No lanzamos excepción para no afectar el flujo de finalización del tramo
        }
    }
    
    /**
     * Cambia el estado del contenedor (método genérico)
     * 
     * @param contenedorId ID del contenedor en pedidos-service
     * @param nuevoEstado Nuevo estado del contenedor
     */
    private void cambiarEstadoContenedor(Long contenedorId, String nuevoEstado) {
        try {
            log.info("Cambiando estado de contenedor {} a {}", contenedorId, nuevoEstado);
            
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("estado", nuevoEstado);
            
            // Obtener token JWT del contexto de seguridad
            String token = null;
            try {
                Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
                token = jwt.getTokenValue();
            } catch (Exception e) {
                log.warn("No se pudo obtener token JWT: {}", e.getMessage());
            }
            
            var requestSpec = webClient.put()
                    .uri(pedidosServiceUrl + "/api/contenedores/{id}/estado", contenedorId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(BodyInserters.fromValue(requestBody));
            
            // Agregar token si está disponible
            if (token != null) {
                final String bearerToken = token;
                requestSpec = requestSpec.header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);
            }
            
            requestSpec.retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(5))
                    .block();
            
            log.info("Contenedor {} cambiado a {} exitosamente en pedidos-service", contenedorId, nuevoEstado);
            
        } catch (Exception e) {
            log.error("Error al cambiar estado de contenedor {} a {}: {}", 
                contenedorId, nuevoEstado, e.getMessage(), e);
            // No lanzamos excepción para no afectar el flujo
        }
    }
    
    /**
     * Notifica que un contenedor ha sido cargado en un vehículo
     * Cambia el estado del contenedor a CARGADO
     * 
     * @param contenedorId ID del contenedor en pedidos-service
     */
    public void notificarContenedorCargado(Long contenedorId) {
        cambiarEstadoContenedor(contenedorId, "CARGADO");
    }
    
    /**
     * Notifica al pedidos-service que un contenedor ha iniciado su viaje
     * Cambia el estado del contenedor a EN_TRANSITO
     * 
     * @param contenedorId ID del contenedor en pedidos-service
     */
    public void notificarInicioContenedor(Long contenedorId) {
        cambiarEstadoContenedor(contenedorId, "EN_TRANSITO");
    }
    
    /**
     * Notifica que un contenedor ha llegado a un depósito intermedio
     * Cambia el estado del contenedor a EN_DEPOSITO
     * 
     * @param contenedorId ID del contenedor en pedidos-service
     */
    public void notificarContenedorEnDeposito(Long contenedorId) {
        cambiarEstadoContenedor(contenedorId, "EN_DEPOSITO");
    }
    
    /**
     * Notifica al pedidos-service que un contenedor ha sido entregado
     * Cambia el estado del contenedor a ENTREGADO
     * 
     * @param contenedorId ID del contenedor en pedidos-service
     */
    public void notificarFinalizacionContenedor(Long contenedorId) {
        cambiarEstadoContenedor(contenedorId, "ENTREGADO");
    }
}
