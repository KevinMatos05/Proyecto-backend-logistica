package ar.edu.utn.frc.pedidos.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para recibir estimaciones de ruta desde el microservicio de logística
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstimacionRutaDTO {
    private Double distanciaKm;
    private Double tiempoHoras;
    private Double costoEstimado;
    private String origen;
    private String destino;
    private Boolean exito;
    private String error;
    private Object geometry; // GeoJSON LineString con las coordenadas de la ruta (para dibujar en el mapa)
}
