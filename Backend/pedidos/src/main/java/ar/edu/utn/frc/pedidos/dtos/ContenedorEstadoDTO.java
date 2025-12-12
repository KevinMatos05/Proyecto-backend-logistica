package ar.edu.utn.frc.pedidos.dtos;

import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para consultar el estado de un contenedor
 * Incluye información de la solicitud asociada si existe
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContenedorEstadoDTO {
    
    // Información del contenedor
    private String identificacionUnica;
    private Double peso;
    private Double volumen;
    private String estadoContenedor;
    
    // Información del cliente dueño
    private String clienteNombre;
    private String clienteApellido;
    private String clienteDni;
    
    // Información de la solicitud activa (si existe)
    private boolean tieneSolicitudActiva;
    private String numeroSolicitud;
    private EstadoSolicitud estadoSolicitud;
    private Double origenLatitud;
    private Double origenLongitud;
    private Double destinoLatitud;
    private Double destinoLongitud;
    private Double costoEstimado;
    private Double tiempoEstimado;
    private Long rutaId;
}
