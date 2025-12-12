package ar.edu.utn.frc.logistica.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CiudadDTO {
    private Long id;
    private String nombre;
    private String provincia;
    private Double latitud;
    private Double longitud;
    private String descripcion;
}
