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
public class CrearDepositoDTO {
    
    @NotBlank(message = "El nombre no puede estar vacío")
    private String nombre;
    
    @NotBlank(message = "La dirección no puede estar vacía")
    private String direccion;
    
    @NotBlank(message = "La latitud no puede estar vacía")
    private String latitud;
    
    @NotNull(message = "La longitud no puede ser nula")
    private Double longitud;
    
    @NotNull(message = "El costo de estadía diario no puede ser nulo")
    @Positive(message = "El costo de estadía diario debe ser positivo")
    private Integer costoEstadiaDiario;
}
