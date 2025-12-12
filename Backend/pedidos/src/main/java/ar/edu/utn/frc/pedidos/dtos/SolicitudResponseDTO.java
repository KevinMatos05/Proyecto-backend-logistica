package ar.edu.utn.frc.pedidos.dtos;

import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SolicitudResponseDTO {
    private Long id;
    private String numeroSolicitud;
    private ClienteResponseDTO cliente;
    private ContenedorResponseDTO contenedor;
    
    // Ubicaciones
    private String ciudadOrigen;
    private String ciudadDestino;
    private Double origenLatitud;
    private Double origenLongitud;
    private Double destinoLatitud;
    private Double destinoLongitud;
    
    // Costos y tiempos
    private Double costoEstimado;
    private Double tiempoEstimado;
    private Double costoFinal;
    private Double tiempoReal;
    
    private EstadoSolicitud estado;
    private Long idRuta;
}
