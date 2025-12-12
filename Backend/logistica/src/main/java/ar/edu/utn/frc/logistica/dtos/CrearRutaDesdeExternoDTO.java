package ar.edu.utn.frc.logistica.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO para crear una ruta completa con sus tramos desde un microservicio externo (pedidos)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearRutaDesdeExternoDTO {
    
    @NotEmpty(message = "La ruta debe tener al menos un tramo")
    @Valid
    private List<TramoExternoDTO> tramos;
    
    /**
     * ID de la solicitud en el microservicio de pedidos
     * Permite vincular la ruta con la solicitud que la generó
     */
    private Long solicitudId;
    
    /**
     * DTO simplificado para crear tramos desde el exterior
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TramoExternoDTO {
        private Double origenLat;
        private Double origenLong;
        private Double destinoLat;
        private Double destinoLong;
        private String tipo;
        private Double costoAproximado;
        private Long depositoOrigenId;
        private Long depositoDestinoId;
    }
}
