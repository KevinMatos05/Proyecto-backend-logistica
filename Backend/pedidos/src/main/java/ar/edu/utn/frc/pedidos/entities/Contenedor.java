package ar.edu.utn.frc.pedidos.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Contenedor implements ar.edu.utn.frc.pedidos.interfaces.IContenedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String identificacionUnica;
    private Double peso;
    private Double volumen;
    private String estado;
    
    // Relación con Cliente - Un contenedor pertenece a un cliente
    @ManyToOne
    @JsonBackReference
    @JoinColumn(name="cliente_id", nullable = false)
    private Cliente cliente;
    
    @Override
    public String getIdentificacion() {
        return this.identificacionUnica;
    }
}
