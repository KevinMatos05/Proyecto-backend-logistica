package ar.edu.utn.frc.logistica.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO para la respuesta de OSRM
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OsrmResponseDTO {
    private String code;
    private List<Route> routes;
    private List<Waypoint> waypoints;
    
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Route {
        private Double distance; // En metros
        private Double duration; // En segundos
        private String weightName;
        private Double weight;
        private List<Leg> legs;
        private Object geometry; // GeoJSON LineString con las coordenadas de la ruta
    }
    
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Leg {
        private Double distance; // En metros
        private Double duration; // En segundos
        private String summary;
    }
    
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Waypoint {
        private String name;
        private List<Double> location; // [longitud, latitud]
    }
}
