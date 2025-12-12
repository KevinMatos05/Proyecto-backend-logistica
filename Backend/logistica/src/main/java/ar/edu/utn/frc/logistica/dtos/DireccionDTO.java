package ar.edu.utn.frc.logistica.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para representar una dirección geocodificada con Nominatim
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DireccionDTO {
    
    // Dirección ingresada por el usuario
    private String direccionCompleta;
    
    // Coordenadas obtenidas de Nominatim
    private Double latitud;
    private Double longitud;
    
    // Ciudad más cercana de nuestra base de datos
    private Long ciudadId;
    private String ciudadNombre;
    
    // Información adicional de Nominatim
    private String displayName;      // Dirección formateada por Nominatim
    private String localidad;
    private String provincia;
    private String pais;
}
