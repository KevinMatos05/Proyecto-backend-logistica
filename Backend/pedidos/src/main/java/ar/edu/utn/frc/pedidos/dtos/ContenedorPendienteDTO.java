package ar.edu.utn.frc.pedidos.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para contenedores pendientes de entrega
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContenedorPendienteDTO {
    
    // Datos del contenedor
    private Long idContenedor;
    private String identificacionUnica;
    private String estadoContenedor;
    private Double peso;
    private Double volumen;
    
    // Datos del cliente
    private Long idCliente;
    private String nombreCliente;
    private String emailCliente;
    
    // Datos de la solicitud
    private Long idSolicitud;
    private String numeroSolicitud;
    private String estadoSolicitud;
    
    // Coordenadas de origen
    private Double origenLatitud;
    private Double origenLongitud;
    
    // Coordenadas de destino
    private Double destinoLatitud;
    private Double destinoLongitud;
    
    // Ubicación actual (según estado del contenedor)
    private Double latitudActual;
    private Double longitudActual;
    private String ubicacionDescripcion;
}
