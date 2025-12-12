package ar.edu.utn.frc.pedidos.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * DTO para opciones estratégicas de ruta con heurística de optimización
 * Versión simplificada para el operador sin detalles técnicos de coordenadas
 * 
 * La generación de opciones usa la "Elipse de Eficiencia" para filtrar depósitos candidatos
 * antes de realizar costosas llamadas a OSRM, mejorando el rendimiento del sistema
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class OpcionRutaDTO {
    private Integer idOpcion;
    private String descripcion;
    private String etiqueta; 
    private Boolean pasaPorDeposito;
    private String nombreDeposito;
    private Long idDeposito;
    private Integer cantidadTramos;
    private Double distanciaTotalKm;
    private Double costoTotal;
    private Double tiempoEstimadoHs;
    private List<Long> idsDepositos; // IDs para usar en el POST de asignación
    private List<String> nombresDepositos; // Nombres para mostrar en el Frontend
}
