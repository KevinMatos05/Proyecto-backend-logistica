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
public class CamionRequestDTO {
    
    @NotBlank(message = "El dominio es obligatorio")
    private String dominio;
    
    @NotBlank(message = "El nombre del transportista es obligatorio")
    private String nombreTransportista;
    
    @NotBlank(message = "El teléfono es obligatorio")
    private String telefono;
    
    @NotNull(message = "La capacidad de peso es obligatoria")
    @Positive(message = "La capacidad de peso debe ser positiva")
    private Integer capacidadPeso;
    
    @NotNull(message = "La capacidad de volumen es obligatoria")
    @Positive(message = "La capacidad de volumen debe ser positiva")
    private Integer capacidadVolumen;
    
    private Boolean disponibilidad;
    
    @NotNull(message = "El consumo de combustible es obligatorio")
    @Positive(message = "El consumo de combustible debe ser positivo")
    private Double consumoCombustible;
    
    private Double costoKm;
    
    @NotNull(message = "El ID de la tarifa es obligatorio")
    private Long tarifaId;
}
