package ar.edu.utn.frc.pedidos.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrearSolicitudDTO {
    // Se va a usar para transferir datos al crear una solicitud en estado BORRADOR

    // Cliente (si no existe se crea, si existe se reutiliza)
    @NotBlank(message = "El nombre del cliente no puede estar vacío")
    private String nombreCliente;
    
    @NotBlank(message = "El apellido del cliente no puede estar vacío")
    private String apellidoCliente;
    
    @NotBlank(message = "El DNI del cliente no puede estar vacío")
    @Pattern(regexp = "\\d+", message = "El DNI solo puede contener números")
    @Size(min = 7, message = "El DNI debe tener al menos 7 dígitos")
    private String dniCliente;
    
    @NotBlank(message = "El teléfono del cliente no puede estar vacío")
    @Size(min = 8, message = "El teléfono debe tener al menos 8 dígitos")
    private String telefonoCliente;
    
    @NotBlank(message = "El email del cliente no puede estar vacío")
    @Email(message = "El email debe ser válido")
    private String emailCliente;
    
    private String direccionCliente;
    
    @NotBlank(message = "La contraseña no puede estar vacía")
    @Size(min = 5, message = "La contraseña debe tener al menos 5 caracteres")
    private String passwordCliente; // Contraseña para crear usuario en Keycloak (solo si es nuevo)

    // Contenedor del cliente para esta solicitud
    @NotBlank(message = "La identificación única no puede estar vacía")
    @Size(min = 3, message = "La identificación única debe tener al menos 3 caracteres")
    private String identificacionUnica; // Identificación del contenedor del cliente
    
    @NotNull(message = "El peso no puede ser nulo")
    @Positive(message = "El peso debe ser un número positivo")
    private Double peso;
    
    @NotNull(message = "El volumen no puede ser nulo")
    @Positive(message = "El volumen debe ser un número positivo")
    private Double volumen;
    
    // Nota: Las coordenadas, costos y tiempos se agregarán cuando la solicitud pase a estado PROGRAMADA
}