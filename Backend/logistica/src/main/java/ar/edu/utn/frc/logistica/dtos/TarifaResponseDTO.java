package ar.edu.utn.frc.logistica.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TarifaResponseDTO {
    private Long id;
    private Double costoKmBase;
    private Double valorLitroCombustible;
    private Double cargoGestionPorTramo;
    private String fechaVigenciaDesde;
    private String fechaVigenciaHasta;
}
