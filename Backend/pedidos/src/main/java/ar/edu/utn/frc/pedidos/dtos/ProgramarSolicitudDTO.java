package ar.edu.utn.frc.pedidos.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO para programar una solicitud (cambiar de BORRADOR a PROGRAMADA)
 * Solo requiere coordenadas - el costo y tiempo se calculan automáticamente con OSRM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgramarSolicitudDTO {
    
    // OPCIÓN 1: Ubicaciones por Ciudad ID
    private Long ciudadOrigenId;
    private Long ciudadDestinoId;
    
    // OPCIÓN 2: Ubicaciones por dirección completa (se geocodifican automáticamente)
    private String direccionOrigen;
    private String direccionDestino;
    
    // OPCIÓN 3: Ubicaciones por coordenadas manuales (para casos especiales)
    private Double origenLatitud;
    private Double origenLongitud;
    private Double destinoLatitud;
    private Double destinoLongitud;
    
    /**
     * Lista de IDs de depósitos intermedios (opcional)
     * Si se especifica, la estimación considerará: origen → dep1 → dep2 → destino
     */
    private List<Long> depositosIds;

    // Estimaciones (DEPRECADOS - se calculan automáticamente con OSRM)
    @Deprecated
    private Double costoEstimado;
    @Deprecated
    private Double tiempoEstimado;
    
    // ID de la ruta asignada (opcional)
    private Long rutaId;
}
