package ar.edu.utn.frc.pedidos.clients;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@Component
public class LogisticaCiudadClient {

    private final RestTemplate restTemplate;
    private final String logisticaServiceUrl;

    public LogisticaCiudadClient(
            RestTemplate restTemplate,
            @Value("${logistica.service.url:http://logistica-service:8081}") String logisticaServiceUrl) {
        this.restTemplate = restTemplate;
        this.logisticaServiceUrl = logisticaServiceUrl;
    }

    /**
     * Obtiene una ciudad por ID desde logística-service
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> obtenerCiudadPorId(Long ciudadId) {
        try {
            String url = String.format("%s/api/ciudades/%d", logisticaServiceUrl, ciudadId);
            log.info("Consultando ciudad por ID en logística: {}", url);
            
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            log.info("Ciudad obtenida: {}", response);
            return response;
            
        } catch (Exception e) {
            log.error("Error al obtener ciudad por ID {}: {}", ciudadId, e.getMessage());
            throw new RuntimeException("No se pudo obtener la ciudad con ID: " + ciudadId, e);
        }
    }

    /**
     * Obtiene una ciudad por nombre desde logística-service
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> obtenerCiudadPorNombre(String nombre) {
        try {
            String url = String.format("%s/api/ciudades/nombre/%s", logisticaServiceUrl, nombre);
            log.info("Consultando ciudad por nombre en logística: {}", url);
            
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            log.info("Ciudad obtenida: {}", response);
            return response;
            
        } catch (Exception e) {
            log.error("Error al obtener ciudad por nombre {}: {}", nombre, e.getMessage());
            throw new RuntimeException("No se pudo obtener la ciudad: " + nombre, e);
        }
    }
}
