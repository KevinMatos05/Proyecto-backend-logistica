package ar.edu.utn.frc.pedidos.entities;

import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Solicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String numeroSolicitud;
    private LocalDateTime fechaCreacion;
    
    // Ciudades de origen y destino (nombres o IDs)
    private String ciudadOrigen;
    private String ciudadDestino;
    
    // Coordenadas de origen y destino (calculadas desde la ciudad)
    private Double origenLatitud;
    private Double origenLongitud;
    private Double destinoLatitud;
    private Double destinoLongitud;
    
    private Double costoEstimado;
    private Double tiempoEstimado;
    private Double costoFinal;
    private Double tiempoReal;

    @Enumerated(EnumType.STRING) // Guardar el enum como String en la base de datos
    private EstadoSolicitud estado;

    // relación con Cliente
    @ManyToOne
    @JoinColumn(name="cliente_id")
    private Cliente cliente;

    // relación con Contenedor (ManyToOne)
    @ManyToOne
    @JoinColumn(name="contenedor_id")
    private Contenedor contenedor;

    // ruta no se mapea porque está en otro MS
    // Se guarda el idRuta externo momentaneamente
    private Long idRuta;
    
    // PrePersist para garantizar que la fechaCreación se establezca antes de 
    // guardar la entidad en la base de datos
    @PrePersist
    public void prePersist() {
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }
}
