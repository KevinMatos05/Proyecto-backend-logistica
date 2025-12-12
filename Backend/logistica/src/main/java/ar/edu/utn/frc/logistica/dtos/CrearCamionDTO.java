package ar.edu.utn.frc.logistica.dtos;

import jakarta.validation.constraints.NotBlank;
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
public class CrearCamionDTO {
    
    @NotBlank(message = "El dominio no puede estar vacío")
    private String dominio;
    
    @NotBlank(message = "El nombre del transportista no puede estar vacío")
    private String nombreTransportista;
    
    private String telefono;
    
    @NotNull(message = "La capacidad de peso no puede ser nula")
    @Positive(message = "La capacidad de peso debe ser positiva")
    private Integer capacidadPeso;
    
    @NotNull(message = "La capacidad de volumen no puede ser nula")
    @Positive(message = "La capacidad de volumen debe ser positiva")
    private Integer capacidadVolumen;
    
    private Boolean disponibilidad;
    
    @NotNull(message = "El consumo de combustible no puede ser nulo")
    @Positive(message = "El consumo de combustible debe ser positivo")
    private Double consumoCombustible;
    
    @NotNull(message = "El costo por km no puede ser nulo")
    @Positive(message = "El costo por km debe ser positivo")
    private Double costoKm;
    
    private Long tarifaId;
}
