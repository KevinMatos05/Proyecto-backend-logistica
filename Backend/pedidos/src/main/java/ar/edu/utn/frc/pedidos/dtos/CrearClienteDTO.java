package ar.edu.utn.frc.pedidos.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearClienteDTO {
    
    @NotBlank(message = "El nombre no puede estar vacío")
    private String nombre;
    
    @NotBlank(message = "El apellido no puede estar vacío")
    private String apellido;
    
    @NotBlank(message = "El email no puede estar vacío")
    private String email;
    
    @NotBlank(message = "El DNI no puede estar vacío")
    private String dni;
    
    @NotBlank(message = "El teléfono no puede estar vacío")
    private String telefono;
    
    @NotBlank(message = "La contraseña no puede estar vacía")
    private String password;
    
    private String direccion;
}
