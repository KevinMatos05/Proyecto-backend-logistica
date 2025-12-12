package ar.edu.utn.frc.logistica.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO con resultado calculado de una ruta
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RutaCalculadaDTO {
    private Double distanciaKm;
    private Double tiempoHoras;
    private Double costoEstimado; // Costo calculado con la fórmula del TPI
    private String origen;
    private String destino;
    private Boolean exito;
    private String error;
    private Object geometry; // GeoJSON LineString con las coordenadas de la ruta (para dibujar en el mapa)
}
