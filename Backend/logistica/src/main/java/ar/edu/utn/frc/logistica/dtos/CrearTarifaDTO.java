package ar.edu.utn.frc.logistica.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearTarifaDTO {
    
    @NotNull(message = "El costo por km base no puede ser nulo")
    @Positive(message = "El costo por km base debe ser positivo")
    private Double costoKmBase;
    
    @NotNull(message = "El valor del litro de combustible no puede ser nulo")
    @Positive(message = "El valor del litro de combustible debe ser positivo")
    private Double valorLitroCombustible;
    
    @NotNull(message = "El cargo de gestión por tramo no puede ser nulo")
    @Positive(message = "El cargo de gestión por tramo debe ser positivo")
    private Double cargoGestionPorTramo;
    
    @NotNull(message = "La fecha de vigencia desde no puede ser nula")
    private String fechaVigenciaDesde;
    
    private String fechaVigenciaHasta;
}
