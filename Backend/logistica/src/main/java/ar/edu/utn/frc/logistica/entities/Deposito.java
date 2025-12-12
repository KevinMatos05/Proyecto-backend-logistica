package ar.edu.utn.frc.logistica.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@jakarta.persistence.Table(uniqueConstraints = {
    @jakarta.persistence.UniqueConstraint(columnNames = {"nombre"}, name = "uk_deposito_nombre")
})
public class Deposito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre del depósito no puede estar vacío")
    @jakarta.persistence.Column(unique = true)
    private String nombre;
    
    @NotBlank(message = "La dirección no puede estar vacía")
    private String direccion;
    
    @NotBlank(message = "La latitud no puede estar vacía")
    private String latitud;
    
    @NotNull(message = "La longitud no puede ser nula")
    @DecimalMin(value = "-180.0", message = "La longitud debe estar entre -180 y 180 grados")
    @DecimalMax(value = "180.0", message = "La longitud debe estar entre -180 y 180 grados")
    private Double longitud;  
    
    @NotNull(message = "El costo de estadía diario no puede ser nulo")
    @PositiveOrZero(message = "El costo de estadía diario debe ser cero o positivo")
    private Integer costoEstadiaDiario;
}
