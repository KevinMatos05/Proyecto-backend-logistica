package ar.edu.utn.frc.logistica.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Column;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@jakarta.persistence.Table(name = "Camion", uniqueConstraints = {
    @jakarta.persistence.UniqueConstraint(columnNames = {"dominio"}, name = "uk_camion_dominio")
})
public class Camion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El dominio no puede estar vacío")
    @Pattern(regexp = "^[A-Z]{2,3}[0-9]{3}[A-Z]{0,2}$", message = "Formato de dominio inválido (ej: ABC123 o AB123CD)")
    @Column(name = "dominio", unique = true)
    private String dominio;
    
    @NotBlank(message = "El nombre del transportista no puede estar vacío")
    @Column(name = "nombre_transportista")
    private String nombreTransportista;
    
    @Pattern(regexp = "^[+]?[0-9\\s\\-]{8,20}$", message = "Formato de teléfono inválido")
    @Column(name = "telefono")
    private String telefono;
    
    @NotNull(message = "La capacidad de peso no puede ser nula")
    @Positive(message = "La capacidad de peso debe ser positiva")
    @Column(name = "capacidad_peso")
    private Integer capacidadPeso;
    
    @NotNull(message = "La capacidad de volumen no puede ser nula")
    @Positive(message = "La capacidad de volumen debe ser positiva")
    @Column(name = "capacidad_volumen")
    private Integer capacidadVolumen;
    
    @NotNull(message = "La disponibilidad no puede ser nula")
    @Column(name = "disponibilidad")
    private Boolean disponibilidad;
    
    @NotNull(message = "El consumo de combustible no puede ser nulo")
    @Positive(message = "El consumo de combustible debe ser positivo")
    @Column(name = "consumo_combustible")
    private Double consumoCombustible;
    
    @NotNull(message = "El costo por kilómetro no puede ser nulo")
    @Positive(message = "El costo por kilómetro debe ser positivo")
    @Column(name = "costo_km")
    private Double costoKm;
    
    public boolean esAptoPara(ar.edu.utn.frc.logistica.interfaces.IContenedor contenedor) {
        if (contenedor == null) {
            throw new IllegalArgumentException("El contenedor no puede ser null");
        }
        
        if (contenedor.getPeso() == null || contenedor.getPeso() <= 0) {
            throw new IllegalArgumentException("El peso del contenedor debe ser un valor positivo");
        }
        
        if (contenedor.getVolumen() == null || contenedor.getVolumen() <= 0) {
            throw new IllegalArgumentException("El volumen del contenedor debe ser un valor positivo");
        }
        
        // Convertir Integer a double para la comparación
        double capacidadPesoDouble = this.capacidadPeso != null ? this.capacidadPeso.doubleValue() : 0.0;
        double capacidadVolumenDouble = this.capacidadVolumen != null ? this.capacidadVolumen.doubleValue() : 0.0;
        
        // Verificar si el camión está disponible y tiene capacidad suficiente
        return this.disponibilidad != null && 
               this.disponibilidad && 
               capacidadPesoDouble >= contenedor.getPeso() && 
               capacidadVolumenDouble >= contenedor.getVolumen();
    }

    @ManyToOne
    @JoinColumn(name="tarifa_id")
    private Tarifa tarifa;
}