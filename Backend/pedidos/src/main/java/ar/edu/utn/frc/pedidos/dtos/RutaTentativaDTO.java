package ar.edu.utn.frc.pedidos.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO para representar una ruta tentativa con todos sus tramos
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RutaTentativaDTO {
    private Long idRuta; // null si es tentativa (aún no creada)
    private Double distanciaKm;
    private Double tiempoHoras;
    private Double costoEstimado;
    private Integer cantidadTramos;
    private Integer cantidadDepositos;
    private List<TramoDTO> tramos;
    private String origen;
    private String destino;
    private Object geometry; // GeoJSON LineString con las coordenadas de la ruta (para dibujar en el mapa)
}
