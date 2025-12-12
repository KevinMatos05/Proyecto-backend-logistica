package ar.edu.utn.frc.pedidos.clients;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Cliente para consumir el servicio de geocodificación de logistica-service
 */
@Slf4j
@Component
public class LogisticaGeocodingClient {

    private final RestTemplate restTemplate;
    private final String logisticaServiceUrl;

    public LogisticaGeocodingClient(
            RestTemplate restTemplate,
            @Value("${logistica.service.url:http://logistica-service:8081}") String logisticaServiceUrl) {
        this.restTemplate = restTemplate;
        this.logisticaServiceUrl = logisticaServiceUrl;
    }

    /**
     * Geocodifica una dirección y retorna coordenadas + ciudad asignada
     * 
     * @param direccion Dirección completa (ej: "Av. Corrientes 1234, Buenos Aires, Argentina")
     * @return Map con campos: latitud, longitud, ciudadId, ciudadNombre, displayName, etc.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> geocodificarDireccion(String direccion) {
        try {
            // Usar variable substitution de RestTemplate para evitar problemas de encoding
            String url = logisticaServiceUrl + "/api/geocoding/direccion?direccion={direccion}";
            
            log.info("Geocodificando dirección en logística: {}", direccion);
            
            Map<String, Object> response = restTemplate.getForObject(url, Map.class, direccion);
            
            if (response != null) {
                log.info("Dirección geocodificada - Coordenadas: ({}, {}), Ciudad: {}", 
                        response.get("latitud"), 
                        response.get("longitud"), 
                        response.get("ciudadNombre"));
            }
            
            return response;
        } catch (Exception e) {
            log.error("Error al geocodificar dirección '{}': {}", direccion, e.getMessage());
            throw new RuntimeException("No se pudo geocodificar la dirección: " + direccion, e);
        }
    }
}
