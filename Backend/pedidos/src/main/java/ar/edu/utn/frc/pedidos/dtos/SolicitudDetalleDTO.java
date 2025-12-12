package ar.edu.utn.frc.pedidos.dtos;

import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SolicitudDetalleDTO {
    private Long id;
    private String numeroSeguimiento;
    private EstadoSolicitud estado;
    private LocalDateTime fechaCreacion;
    
    // Datos del cliente
    private String nombreCliente;
    private String apellidoCliente;
    private String dniCliente;
    private String telefonoCliente;
    private String emailCliente;
    private String direccionCliente;
    
    // Datos del contenedor
    private String identificacionUnica;
    private Double peso;
    private Double volumen;
    
    // Ubicaciones
    private Double origenLatitud;
    private Double origenLongitud;
    private Double destinoLatitud;
    private Double destinoLongitud;
    
    // Costos y tiempos
    private Double costoEstimado;
    private Double tiempoEstimado;
    private Double costoFinal;
    private Double tiempoReal;
    
    // Ruta asignada
    private Long rutaId;
}
