package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.dtos.DireccionDTO;
import ar.edu.utn.frc.logistica.entities.Ciudad;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

/**
 * Servicio de geocodificación usando Nominatim (OpenStreetMap)
 * Convierte direcciones de texto a coordenadas geográficas
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GeocodingService {

    private final RestTemplate restTemplate;
    private final CiudadService ciudadService;
    private final ObjectMapper objectMapper;
    
    private static final String NOMINATIM_BASE_URL = "https://nominatim.openstreetmap.org";
    private static final String USER_AGENT = "TPBackLogistica/1.0 (alumno_test@utn.edu.ar)";
    
    public DireccionDTO geocodificarDireccion(String direccion) {
        try {
            log.info("Geocodificando dirección: {}", direccion);
            
            // Decodificar la dirección si viene URL-encoded
            try {
                direccion = java.net.URLDecoder.decode(direccion, java.nio.charset.StandardCharsets.UTF_8);
            } catch (Exception e) {
                // Si falla el decode, usar la dirección original
                log.debug("No se pudo decodificar la dirección, usando original");
            }
            
            // Construir URL manualmente (UriComponentsBuilder puede estar causando problemas)
            // Reemplazar + por %20 para mayor compatibilidad
            String encodedAddress = java.net.URLEncoder.encode(direccion, java.nio.charset.StandardCharsets.UTF_8)
                    .replace("+", "%20");
            
            String urlStr = NOMINATIM_BASE_URL + "/search?format=json&q=" + encodedAddress + 
                         "&addressdetails=1&limit=1&countrycodes=ar";
            
            log.info("URL Nominatim construida: {}", urlStr);
            
            // Usar URI object para evitar que RestTemplate re-codifique la URL
            java.net.URI uri = java.net.URI.create(urlStr);
            
            // Hacer request con headers obligatorios (política de Nominatim)
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("User-Agent", USER_AGENT);
            // headers.set("Referer", "http://localhost:8081"); // Referer localhost a veces es bloqueado
            headers.set("Accept", "application/json");
            headers.set("Accept-Language", "es-AR,es;q=0.9");
            org.springframework.http.HttpEntity<String> entity = new org.springframework.http.HttpEntity<>(headers);
            
            // Agregar delay para respetar rate limit de Nominatim (1 req/sec)
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            
            String response = restTemplate.exchange(
                    uri, 
                    org.springframework.http.HttpMethod.GET, 
                    entity, 
                    String.class
            ).getBody();
            
            log.info("===== DEBUG NOMINATIM =====");
            log.info("URL final: {}", uri);
            log.info("Response es null?: {}", response == null);
            if (response != null) {
                log.info("Response length: {}", response.length());
                log.info("Response completa: {}", response);
            }
            log.info("===========================");
            
            // Parsear respuesta JSON
            JsonNode jsonArray = objectMapper.readTree(response);
            
            log.info("Nominatim retornó {} resultados", jsonArray.size());
            log.info("jsonArray.isEmpty()?: {}", jsonArray.isEmpty());
            log.info("jsonArray.isArray()?: {}", jsonArray.isArray());
            
            if (jsonArray.isEmpty() || !jsonArray.isArray() || jsonArray.size() == 0) {
                log.error("Nominatim no encontró resultados. URL completa: {}", uri);
                log.error("Response JSON: {}", response);
                throw new RuntimeException("No se encontraron resultados para la dirección: " + direccion);
            }
            
            JsonNode firstResult = jsonArray.get(0);
            
            // Extraer coordenadas
            double lat = firstResult.get("lat").asDouble();
            double lon = firstResult.get("lon").asDouble();
            
            log.info("Coordenadas encontradas: lat={}, lon={}", lat, lon);
            
            // Encontrar ciudad más cercana
            Ciudad ciudadCercana = encontrarCiudadMasCercana(lat, lon);
            
            // Extraer detalles de la dirección
            JsonNode address = firstResult.get("address");
            
            return DireccionDTO.builder()
                    .direccionCompleta(direccion)
                    .latitud(lat)
                    .longitud(lon)
                    .ciudadId(ciudadCercana.getId())
                    .ciudadNombre(ciudadCercana.getNombre())
                    .displayName(firstResult.get("display_name").asText())
                    .localidad(extractAddressField(address, "city", "town", "village"))
                    .provincia(extractAddressField(address, "state", "province"))
                    .pais(extractAddressField(address, "country"))
                    .build();
            
        } catch (Exception e) {
            log.error("Error al geocodificar dirección '{}': {}", direccion, e.getMessage());
            throw new RuntimeException("Error en geocodificación: " + e.getMessage(), e);
        }
    }
    
    /**
     * Encuentra la ciudad más cercana a unas coordenadas dadas
     * Usa la fórmula de Haversine para calcular distancias
     */
    private Ciudad encontrarCiudadMasCercana(double lat, double lon) {
        List<Ciudad> todasLasCiudades = ciudadService.findAll();
        
        if (todasLasCiudades.isEmpty()) {
            throw new RuntimeException("No hay ciudades cargadas en la base de datos");
        }
        
        Ciudad ciudadMasCercana = null;
        double distanciaMinima = Double.MAX_VALUE;
        
        for (Ciudad ciudad : todasLasCiudades) {
            double distancia = calcularDistanciaHaversine(
                    lat, lon, 
                    ciudad.getLatitud(), 
                    ciudad.getLongitud()
            );
            
            if (distancia < distanciaMinima) {
                distanciaMinima = distancia;
                ciudadMasCercana = ciudad;
            }
        }
        
        log.info("Ciudad más cercana: {} (distancia: {} km)", 
                ciudadMasCercana.getNombre(), 
                String.format("%.2f", distanciaMinima));
        
        return ciudadMasCercana;
    }
    
    /**
     * Calcula la distancia entre dos puntos geográficos usando la fórmula de Haversine
     * @return Distancia en kilómetros
     */
    private double calcularDistanciaHaversine(double lat1, double lon1, double lat2, double lon2) {
        final double RADIO_TIERRA_KM = 6371.0;
        
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon / 2) * Math.sin(dLon / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        return RADIO_TIERRA_KM * c;
    }
    
    /**
     * Extrae un campo del objeto address de Nominatim probando múltiples nombres
     */
    private String extractAddressField(JsonNode address, String... fieldNames) {
        if (address == null) {
            return null;
        }
        
        for (String fieldName : fieldNames) {
            JsonNode field = address.get(fieldName);
            if (field != null && !field.isNull()) {
                return field.asText();
            }
        }
        
        return null;
    }
}
