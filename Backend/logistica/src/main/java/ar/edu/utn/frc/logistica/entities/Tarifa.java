package ar.edu.utn.frc.logistica.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@jakarta.persistence.Table(uniqueConstraints = {
    @jakarta.persistence.UniqueConstraint(
        columnNames = {"fechaVigenciaDesde", "fechaVigenciaHasta"}, 
        name = "uk_tarifa_periodo"
    )
})
public class Tarifa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "El costo por kilómetro base no puede ser nulo")
    @Positive(message = "El costo por kilómetro base debe ser positivo")
    private Double costoKmBase;
    
    @NotNull(message = "El valor del litro de combustible no puede ser nulo")
    @Positive(message = "El valor del litro de combustible debe ser positivo")
    private Double valorLitroCombustible;
    
    @NotNull(message = "El cargo de gestión por tramo no puede ser nulo")
    @Positive(message = "El cargo de gestión por tramo debe ser positivo")
    private Double cargoGestionPorTramo;
    
    @NotNull(message = "La fecha de vigencia desde no puede ser nula")
    private String fechaVigenciaDesde;
    
    @NotNull(message = "La fecha de vigencia hasta no puede ser nula")
    private String fechaVigenciaHasta;
    
    @PrePersist
    @PreUpdate
    private void validarFechas() {
        if (fechaVigenciaDesde != null && fechaVigenciaHasta != null) {
            try {
                LocalDate desde = LocalDate.parse(fechaVigenciaDesde, DateTimeFormatter.ISO_LOCAL_DATE);
                LocalDate hasta = LocalDate.parse(fechaVigenciaHasta, DateTimeFormatter.ISO_LOCAL_DATE);
                
                if (desde.isAfter(hasta)) {
                    throw new IllegalArgumentException(
                        "La fecha de vigencia desde (" + fechaVigenciaDesde + 
                        ") no puede ser posterior a la fecha hasta (" + fechaVigenciaHasta + ")"
                    );
                }
            } catch (Exception e) {
                if (e instanceof IllegalArgumentException) {
                    throw e;
                }
                throw new IllegalArgumentException("Las fechas deben estar en formato ISO (YYYY-MM-DD)");
            }
        }
    }
}