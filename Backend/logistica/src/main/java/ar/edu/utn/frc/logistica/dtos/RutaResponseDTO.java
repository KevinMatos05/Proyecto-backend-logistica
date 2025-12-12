package ar.edu.utn.frc.logistica.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RutaResponseDTO {
    private Long id;
    private Integer cantidadTramos;
    private Integer cantidadDepositos;
    private String fechaCreacion;
    private String fechaActualizacion;
    private List<TramoResponseDTO> tramos;
}
