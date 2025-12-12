package ar.edu.utn.frc.logistica.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO para crear una ruta con depósitos intermedios
 * Recibe las coordenadas de origen/destino y una lista de IDs de depósitos
 * para construir una ruta multi-tramo (origen → depot1 → depot2 → destino)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearRutaConDepositosDTO {
    
    /**
     * Coordenadas del punto de origen
     */
    private Double origenLat;
    private Double origenLon;
    
    /**
     * Coordenadas del punto de destino
     */
    private Double destinoLat;
    private Double destinoLon;
    
    /**
     * Lista de IDs de depósitos en orden de visita
     * Ejemplo: [5, 12, 3] → origen → deposito5 → deposito12 → deposito3 → destino
     * Si es null o vacía, se crea una ruta directa sin depósitos
     */
    private List<Long> depositosIntermedios;
    
    /**
     * ID de la solicitud en pedidos-service para vincular la ruta
     * Se usa para notificar cuando se finaliza el último tramo
     */
    private Long solicitudId;
    
    /**
     * ID del contenedor en pedidos-service para notificar cambios de estado
     */
    private Long contenedorId;
}
