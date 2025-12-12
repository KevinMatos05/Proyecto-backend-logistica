package ar.edu.utn.frc.pedidos.dtos;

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
public class CrearContenedorDTO {
    
    @NotBlank(message = "El tipo no puede estar vacío")
    private String tipo;
    
    @NotNull(message = "El peso no puede ser nulo")
    @Positive(message = "El peso debe ser positivo")
    private Double peso;
    
    @NotNull(message = "El volumen no puede ser nulo")
    @Positive(message = "El volumen debe ser positivo")
    private Double volumen;
    
    @NotBlank(message = "La descripción de carga no puede estar vacía")
    private String descripcionCarga;
    
    private Boolean refrigerado;
    
    private Boolean peligroso;
}
