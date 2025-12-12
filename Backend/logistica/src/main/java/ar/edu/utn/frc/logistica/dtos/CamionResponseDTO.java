package ar.edu.utn.frc.logistica.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CamionResponseDTO {
    private Long id;
    private String dominio;
    private String nombreTransportista;
    private String telefono;
    private Integer capacidadPeso;
    private Integer capacidadVolumen;
    private Boolean disponibilidad;
    private Double consumoCombustible;
    private Double costoKm;
    private TarifaResponseDTO tarifa;
}
