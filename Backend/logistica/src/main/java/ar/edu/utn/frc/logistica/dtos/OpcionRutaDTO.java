package ar.edu.utn.frc.logistica.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * DTO para representar una opción estratégica de ruta con heurística de optimización
 * Este DTO simplificado muestra alternativas de negocio al operador
 * sin abrumarlo con detalles técnicos de coordenadas
 * 
 * La generación de opciones usa la "Elipse de Eficiencia" para filtrar depósitos candidatos
 * antes de realizar costosas llamadas a OSRM, mejorando el rendimiento del sistema
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OpcionRutaDTO {
    private Integer idOpcion;
    private String descripcion; // "Ruta Directa (Más Rápida)", "Vía Depósito Central"
    private String etiqueta; // "Mejor Precio 💰", "Más Rápida ⚡", etc.
    private Boolean pasaPorDeposito;
    private String nombreDeposito; // null si es ruta directa
    private Long idDeposito; // null si es ruta directa
    private Integer cantidadTramos;
    private Double distanciaTotalKm;
    private Double costoTotal;
    private Double tiempoEstimadoHs;
    private List<Long> idsDepositos; // IDs para usar en el POST de asignación
    private List<String> nombresDepositos; // Nombres para mostrar en el Frontend ("Vía Junín")
}
