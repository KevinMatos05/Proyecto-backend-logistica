package ar.edu.utn.frc.pedidos.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO para solicitar la creación de una ruta con depósitos a logística
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearRutaConDepositosDTO {
    
    private Double origenLat;
    private Double origenLon;
    private Double destinoLat;
    private Double destinoLon;
    
    /**
     * IDs de depósitos intermedios en orden de visita
     */
    private List<Long> depositosIntermedios;
    
    /**
     * ID de la solicitud para vincular con la ruta
     */
    private Long solicitudId;
}
