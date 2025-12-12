package ar.edu.utn.frc.pedidos.entities;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cliente {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "El nombre no puede estar vacío")
    private String nombre;
    
    @NotBlank(message = "El apellido no puede estar vacío")
    private String apellido;
    
    @NotBlank(message = "El DNI no puede estar vacío")
    @Pattern(regexp = "^[0-9]{7,8}$", message = "El DNI debe tener entre 7 y 8 dígitos numéricos")
    private String dni;
    
    @Pattern(regexp = "^[+]?[0-9\\s\\-]{8,20}$", message = "Formato de teléfono inválido")
    private String telefono;
    
    @Email(message = "Formato de email inválido")
    private String email;
    
    private String direccion;
    private String keycloakId; // ID del usuario en Keycloak

    @OneToMany(mappedBy = "cliente")
    @JsonManagedReference
    private List<Solicitud> solicitudes;
    
    @OneToMany(mappedBy = "cliente")
    @JsonManagedReference
    private List<Contenedor> contenedores;
}