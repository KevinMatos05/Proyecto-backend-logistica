package ar.edu.utn.frc.pedidos.services;

import ar.edu.utn.frc.pedidos.dtos.EstimacionRutaDTO;
import ar.edu.utn.frc.pedidos.dtos.OpcionRutaDTO;
import ar.edu.utn.frc.pedidos.dtos.RutaTentativaDTO;
import ar.edu.utn.frc.pedidos.dtos.TramoDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Servicio para comunicarse con el microservicio de Logística
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LogisticaService {

    private final RestTemplate restTemplate;

    @Value("${logistica.service.url}")
    private String logisticaServiceUrl;

    /**
     * Crea los headers HTTP con el token JWT propagado desde el contexto de seguridad
     */
    private HttpHeaders createAuthHeaders() {
        HttpHeaders headers = new HttpHeaders();
        try {
            Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            String tokenValue = jwt.getTokenValue();
            headers.set("Authorization", "Bearer " + tokenValue);
        } catch (Exception e) {
            log.warn("No se pudo obtener token JWT del contexto de seguridad: {}", e.getMessage());
        }
        return headers;
    }

    /**
     * Obtiene una estimación única de ruta desde el microservicio de logística
     * Este es el método que debe usarse para programar solicitudes
     * 
     * @param latOrigen Latitud origen
     * @param lonOrigen Longitud origen
     * @param latDestino Latitud destino
     * @param lonDestino Longitud destino
     * @return Estimación de la ruta con costo calculado por logística
     */
    public EstimacionRutaDTO obtenerEstimacion(
            Double latOrigen, Double lonOrigen,
            Double latDestino, Double lonDestino) throws ServiceException {
        
        try {
            log.info("Consultando estimación a logística: ({},{}) → ({},{})", 
                lonOrigen, latOrigen, lonDestino, latDestino);
            
            // Llamar al endpoint limpio GET /api/rutas con query params
            String url = String.format(
                "%s/api/rutas?lonOrigen=%f&latOrigen=%f&lonDestino=%f&latDestino=%f",
                logisticaServiceUrl, lonOrigen, latOrigen, lonDestino, latDestino
            );
            
            log.debug("URL logística: {}", url);
            
            // Crear headers con token JWT propagado
            HttpEntity<String> requestEntity = new HttpEntity<>(createAuthHeaders());
            
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                requestEntity,
                new ParameterizedTypeReference<List<Map<String, Object>>>() {}
            );
            
            if (response.getBody() == null || response.getBody().isEmpty()) {
                throw new ServiceException("No se obtuvo respuesta desde logística");
            }
            
            // Tomar la primera ruta (la más óptima)
            Map<String, Object> rutaData = response.getBody().get(0);
            
            Double distanciaKm = getDoubleValue(rutaData, "distanciaKm");
            Double tiempoHoras = getDoubleValue(rutaData, "tiempoHoras");
            Double costoEstimado = getDoubleValue(rutaData, "costoEstimado");
            
            EstimacionRutaDTO estimacion = EstimacionRutaDTO.builder()
                .distanciaKm(distanciaKm)
                .tiempoHoras(tiempoHoras)
                .costoEstimado(costoEstimado)
                .origen(String.format("%.4f,%.4f", latOrigen, lonOrigen))
                .destino(String.format("%.4f,%.4f", latDestino, lonDestino))
                .exito(true)
                .build();
            
            log.info("Estimación obtenida de logística - Distancia: {} km, Tiempo: {} h, Costo: ${}", 
                String.format("%.2f", distanciaKm), 
                String.format("%.2f", tiempoHoras),
                String.format("%.2f", costoEstimado));
            
            return estimacion;
            
        } catch (Exception e) {
            log.error("Error al consultar estimación: {}", e.getMessage(), e);
            throw new ServiceException("Error al obtener estimación desde logística: " + e.getMessage());
        }
    }
    
    /**
     * Obtiene una estimación de ruta con depósitos intermedios
     * 
     * @param latOrigen Latitud origen
     * @param lonOrigen Longitud origen
     * @param latDestino Latitud destino
     * @param lonDestino Longitud destino
     * @param depositosIds Lista de IDs de depósitos intermedios
     * @return Estimación de la ruta multi-tramo con costo total
     */
    public EstimacionRutaDTO obtenerEstimacionConDepositos(
            Double latOrigen, Double lonOrigen,
            Double latDestino, Double lonDestino,
            List<Long> depositosIds) throws ServiceException {
        
        try {
            log.info("Consultando estimación con {} depósitos a logística: ({},{}) → ({},{})", 
                depositosIds.size(), lonOrigen, latOrigen, lonDestino, latDestino);
            
            // Construir URL con parámetros de depósitos
            StringBuilder urlBuilder = new StringBuilder();
            urlBuilder.append(String.format(
                "%s/api/rutas?lonOrigen=%f&latOrigen=%f&lonDestino=%f&latDestino=%f",
                logisticaServiceUrl, lonOrigen, latOrigen, lonDestino, latDestino
            ));
            
            // Agregar depositosIds como query params
            for (Long depositoId : depositosIds) {
                urlBuilder.append("&depositosIds=").append(depositoId);
            }
            
            String url = urlBuilder.toString();
            log.debug("URL logística con depósitos: {}", url);
            
            // Crear headers con token JWT propagado
            HttpEntity<String> requestEntity = new HttpEntity<>(createAuthHeaders());
            
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                requestEntity,
                new ParameterizedTypeReference<List<Map<String, Object>>>() {}
            );
            
            if (response.getBody() == null || response.getBody().isEmpty()) {
                throw new ServiceException("No se obtuvo respuesta desde logística");
            }
            
            // Tomar la primera ruta (la más óptima)
            Map<String, Object> rutaData = response.getBody().get(0);
            
            Double distanciaKm = getDoubleValue(rutaData, "distanciaKm");
            Double tiempoHoras = getDoubleValue(rutaData, "tiempoHoras");
            Double costoEstimado = getDoubleValue(rutaData, "costoEstimado");
            Object geometry = rutaData.get("geometry"); // Extraer geometría GeoJSON
            
            EstimacionRutaDTO estimacion = EstimacionRutaDTO.builder()
                .distanciaKm(distanciaKm)
                .tiempoHoras(tiempoHoras)
                .costoEstimado(costoEstimado)
                .origen(String.format("%.4f,%.4f", latOrigen, lonOrigen))
                .destino(String.format("%.4f,%.4f", latDestino, lonDestino))
                .geometry(geometry) // Propagar geometría
                .exito(true)
                .build();
            
            log.info("Estimación con depósitos obtenida - Distancia: {} km, Tiempo: {} h, Costo: ${}", 
                String.format("%.2f", distanciaKm), 
                String.format("%.2f", tiempoHoras),
                String.format("%.2f", costoEstimado));
            
            return estimacion;
            
        } catch (Exception e) {
            log.error("Error al consultar estimación con depósitos: {}", e.getMessage(), e);
            throw new ServiceException("Error al obtener estimación con depósitos: " + e.getMessage());
        }
    }

    /**
     * Obtiene rutas tentativas desde logística con sus tramos calculados
     * 
     * @param latOrigen Latitud origen
     * @param lonOrigen Longitud origen
     * @param latDestino Latitud destino
     * @param lonDestino Longitud destino
     * @return Lista de rutas tentativas con tramos
     */
    public List<RutaTentativaDTO> obtenerRutasTentativas(
            Double latOrigen, Double lonOrigen,
            Double latDestino, Double lonDestino) throws ServiceException {
        
        try {
            log.info("Consultando rutas alternativas a logística: ({},{}) → ({},{})", 
                lonOrigen, latOrigen, lonDestino, latDestino);
            
            // Llamar al endpoint limpio GET /api/rutas con query params
            String url = String.format(
                "%s/api/rutas?lonOrigen=%f&latOrigen=%f&lonDestino=%f&latDestino=%f",
                logisticaServiceUrl, lonOrigen, latOrigen, lonDestino, latDestino
            );
            
            log.debug("URL logística: {}", url);
            
            // Crear headers con token JWT propagado
            HttpEntity<String> requestEntity = new HttpEntity<>(createAuthHeaders());
            
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                requestEntity,
                new ParameterizedTypeReference<List<Map<String, Object>>>() {}
            );
            
            if (response.getBody() == null || response.getBody().isEmpty()) {
                throw new ServiceException("No se obtuvieron rutas desde logística");
            }
            
            List<RutaTentativaDTO> rutasTentativas = new ArrayList<>();
            int numeroRuta = 1;
            
            for (Map<String, Object> rutaData : response.getBody()) {
                Double distanciaKm = getDoubleValue(rutaData, "distanciaKm");
                Double tiempoHoras = getDoubleValue(rutaData, "tiempoHoras");
                Double costoEstimado = getDoubleValue(rutaData, "costoEstimado");
                Object geometry = rutaData.get("geometry"); // Extraer geometría GeoJSON
                
                // ID temporal positivo para identificar la ruta en el frontend
                Long idRutaTemporal = Long.valueOf(numeroRuta);
                
                // Generar tramos para esta ruta con ID temporal
                List<TramoDTO> tramos = generarTramosParaRuta(
                    latOrigen, lonOrigen, latDestino, lonDestino, distanciaKm, tiempoHoras, costoEstimado, idRutaTemporal);
                
                RutaTentativaDTO ruta = RutaTentativaDTO.builder()
                    .idRuta(idRutaTemporal) // ID temporal positivo (1, 2, 3...)
                    .distanciaKm(distanciaKm)
                    .tiempoHoras(tiempoHoras)
                    .costoEstimado(costoEstimado)
                    .cantidadTramos(tramos.size())
                    .cantidadDepositos(0) // Sin depósitos por ahora
                    .tramos(tramos)
                    .origen(String.format("%.4f,%.4f", latOrigen, lonOrigen))
                    .destino(String.format("%.4f,%.4f", latDestino, lonDestino))
                    .geometry(geometry) // Propagar geometría GeoJSON
                    .build();
                
                rutasTentativas.add(ruta);
                log.info("Ruta alternativa {}: {} km, {} h, ${}", 
                    numeroRuta, 
                    String.format("%.2f", distanciaKm), 
                    String.format("%.2f", tiempoHoras),
                    String.format("%.2f", ruta.getCostoEstimado()));
                numeroRuta++;
            }
            
            return rutasTentativas;
            
        } catch (Exception e) {
            log.error("Error al consultar rutas tentativas: {}", e.getMessage(), e);
            throw new ServiceException("Error al obtener rutas desde logística: " + e.getMessage());
        }
    }

    /**
     * Genera tramos para una ruta (por ahora un solo tramo directo)
     * En el futuro se puede expandir para incluir depósitos intermedios
     */
    private List<TramoDTO> generarTramosParaRuta(
            Double latOrigen, Double lonOrigen,
            Double latDestino, Double lonDestino,
            Double distanciaKm, Double tiempoHoras,
            Double costoEstimado,
            Long idRutaTemporal) {
        
        List<TramoDTO> tramos = new ArrayList<>();
        
        // Generar ID temporal para el tramo (positivo, basado en la ruta)
        // Formato: [idRuta][numeroTramo] -> para ruta 1, tramo 1 = 11
        Long idTramoTemporal = Long.valueOf(idRutaTemporal * 10 + 1);
        
        // Por ahora generamos un solo tramo directo origen → destino
        TramoDTO tramo = TramoDTO.builder()
            .id(idTramoTemporal) // ID temporal positivo
            .origenLat(latOrigen)
            .origenLong(lonOrigen)
            .destinoLat(latDestino)
            .destinoLong(lonDestino)
            .tipo("origen-destino")
            .estado("ESTIMADO")  // Usar mayúsculas para consistencia con el Enum
            .costoAproximado(costoEstimado)
            .costoReal(null)
            .fechaHoraInicio(null)
            .fechaHoraFin(null)
            .idDepositoOrigen(null)
            .idDepositoDestino(null)
            .idCamion(null)
            .build();
        
        tramos.add(tramo);
        
        return tramos;
    }

    /**
     * Crea una ruta en el microservicio de logística con sus tramos
     * 
     * @param rutaTentativa Ruta tentativa seleccionada
     * @param solicitudId ID de la solicitud para vincularla con la ruta
     * @return ID de la ruta creada en logística
     */
    public Long crearRutaEnLogistica(RutaTentativaDTO rutaTentativa, Long solicitudId) throws ServiceException {
        try {
            log.info("Creando ruta en logística con {} tramos para solicitud {}", 
                rutaTentativa.getCantidadTramos(), solicitudId);
            
            // Preparar el DTO para logística
            Map<String, Object> requestBody = new java.util.HashMap<>();
            List<Map<String, Object>> tramosDTO = new ArrayList<>();
            
            for (TramoDTO tramo : rutaTentativa.getTramos()) {
                Map<String, Object> tramoMap = new java.util.HashMap<>();
                tramoMap.put("origenLat", tramo.getOrigenLat());
                tramoMap.put("origenLong", tramo.getOrigenLong());
                tramoMap.put("destinoLat", tramo.getDestinoLat());
                tramoMap.put("destinoLong", tramo.getDestinoLong());
                tramoMap.put("tipo", tramo.getTipo());
                tramoMap.put("costoAproximado", tramo.getCostoAproximado());
                
                if (tramo.getIdDepositoOrigen() != null) {
                    tramoMap.put("depositoOrigenId", tramo.getIdDepositoOrigen());
                }
                if (tramo.getIdDepositoDestino() != null) {
                    tramoMap.put("depositoDestinoId", tramo.getIdDepositoDestino());
                }
                
                tramosDTO.add(tramoMap);
            }
            
            requestBody.put("tramos", tramosDTO);
            requestBody.put("solicitudId", solicitudId); // Vincular con la solicitud
            
            // Llamar al endpoint de logística para crear la ruta real
            String url = String.format("%s/api/rutas/crear-con-tramos", logisticaServiceUrl);
            
            log.debug("URL logística: {}", url);
            
            // Crear headers con token JWT propagado y adjuntar el body
            HttpHeaders headers = createAuthHeaders();
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                new ParameterizedTypeReference<Map<String, Object>>() {}
            );
            
            if (response.getBody() == null) {
                throw new ServiceException("No se obtuvo respuesta al crear la ruta en logística");
            }
            
            Map<String, Object> rutaCreada = response.getBody();
            Long idRutaReal = getLongValue(rutaCreada, "id");
            
            log.info("Ruta creada en logística con ID: {}", idRutaReal);
            
            return idRutaReal;
            
        } catch (Exception e) {
            log.error("Error al crear ruta en logística: {}", e.getMessage(), e);
            throw new ServiceException("Error al crear ruta en logística: " + e.getMessage());
        }
    }

    /**
     * Crea una ruta en logística con depósitos intermedios
     * Este método reemplaza el flujo de rutas tentativas cuando se especifican depósitos
     * 
     * @param origenLat Latitud origen
     * @param origenLon Longitud origen
     * @param destinoLat Latitud destino
     * @param destinoLon Longitud destino
     * @param depositosIntermedios Lista de IDs de depósitos en orden de visita
     * @param solicitudId ID de la solicitud para vincularla
     * @param contenedorId ID del contenedor para notificar cambios de estado
     * @return ID de la ruta creada en logística
     */
    public Long crearRutaConDepositos(
            Double origenLat, Double origenLon,
            Double destinoLat, Double destinoLon,
            List<Long> depositosIntermedios,
            Long solicitudId,
            Long contenedorId) throws ServiceException {
        
        try {
            log.info("=== LLAMADA A crearRutaConDepositos ===");
            log.info("Solicitud ID: {}", solicitudId);
            log.info("Contenedor ID: {}", contenedorId);
            log.info("Origen: {}, {}", origenLat, origenLon);
            log.info("Destino: {}, {}", destinoLat, destinoLon);
            log.info("Depósitos intermedios: {}", depositosIntermedios);
            log.info("Cantidad de depósitos: {}", depositosIntermedios != null ? depositosIntermedios.size() : 0);
            
            // Preparar el DTO para logística
            Map<String, Object> requestBody = new java.util.HashMap<>();
            requestBody.put("origenLat", origenLat);
            requestBody.put("origenLon", origenLon);
            requestBody.put("destinoLat", destinoLat);
            requestBody.put("destinoLon", destinoLon);
            requestBody.put("depositosIntermedios", depositosIntermedios != null ? depositosIntermedios : new ArrayList<>());
            requestBody.put("solicitudId", solicitudId);
            requestBody.put("contenedorId", contenedorId);
            
            log.info("Request body que se enviará a logística: {}", requestBody);
            
            // Llamar al nuevo endpoint de logística para crear ruta con depósitos
            String url = String.format("%s/api/rutas/creacion-con-depositos", logisticaServiceUrl);
            
            log.info("URL logística: {}", url);
            
            // Crear headers con token JWT propagado y adjuntar el body
            HttpHeaders headers = createAuthHeaders();
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                new ParameterizedTypeReference<Map<String, Object>>() {}
            );
            
            if (response.getBody() == null) {
                throw new ServiceException("No se obtuvo respuesta al crear la ruta con depósitos en logística");
            }
            
            Map<String, Object> rutaCreada = response.getBody();
            Long idRutaReal = getLongValue(rutaCreada, "id");
            
            log.info("Ruta con depósitos creada en logística con ID: {}", idRutaReal);
            
            return idRutaReal;
            
        } catch (Exception e) {
            log.error("Error al crear ruta con depósitos en logística: {}", e.getMessage(), e);
            throw new ServiceException("Error al crear ruta con depósitos en logística: " + e.getMessage());
        }
    }

    /**
     * Obtiene opciones estratégicas de ruta desde logística
     * Devuelve alternativas de negocio simplificadas: ruta directa vs rutas con depósitos
     * 
     * @param latOrigen Latitud origen
     * @param lonOrigen Longitud origen
     * @param latDestino Latitud destino
     * @param lonDestino Longitud destino
     * @return Lista de opciones estratégicas
     */
    public List<OpcionRutaDTO> obtenerOpcionesEstrategicas(
            Double latOrigen, Double lonOrigen,
            Double latDestino, Double lonDestino) throws ServiceException {
        
        try {
            log.info("Consultando opciones estratégicas a logística: ({},{}) → ({},{})", 
                lonOrigen, latOrigen, lonDestino, latDestino);
            
            // Llamar al nuevo endpoint de opciones estratégicas
            String url = String.format(
                "%s/api/rutas/opciones-estrategicas?lonOrigen=%f&latOrigen=%f&lonDestino=%f&latDestino=%f",
                logisticaServiceUrl, lonOrigen, latOrigen, lonDestino, latDestino
            );
            
            log.debug("URL logística: {}", url);
            
            // Crear headers con token JWT propagado
            HttpEntity<String> requestEntity = new HttpEntity<>(createAuthHeaders());
            
            ResponseEntity<List<OpcionRutaDTO>> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                requestEntity,
                new ParameterizedTypeReference<List<OpcionRutaDTO>>() {}
            );
            
            if (response.getBody() == null || response.getBody().isEmpty()) {
                throw new ServiceException("No se obtuvieron opciones estratégicas desde logística");
            }
            
            log.info("Opciones estratégicas obtenidas: {}", response.getBody().size());
            
            return response.getBody();
            
        } catch (Exception e) {
            log.error("Error al consultar opciones estratégicas: {}", e.getMessage(), e);
            throw new ServiceException("Error al obtener opciones estratégicas desde logística: " + e.getMessage());
        }
    }

    /**
     * Extrae valor Double de un Map de forma segura
     */
    private Double getDoubleValue(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return 0.0;
        }
        if (value instanceof Double) {
            return (Double) value;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return Double.parseDouble(value.toString());
    }
    
    /**
     * Extrae valor Long de un Map de forma segura
     */
    private Long getLongValue(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return 0L;
        }
        if (value instanceof Long) {
            return (Long) value;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return Long.parseLong(value.toString());
    }
}
