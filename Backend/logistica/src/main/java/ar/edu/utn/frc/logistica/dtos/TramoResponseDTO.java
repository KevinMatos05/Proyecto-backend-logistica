package ar.edu.utn.frc.logistica.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TramoResponseDTO {
    private Long id;
    private Long rutaId;
    private Long camionId;
    private Double origenLat;
    private Double origenLong;
    private Double destinoLat;
    private Double destinoLong;
    private String tipo;
    private String estado;
    private Double costoAproximado;
    private Double costoReal;
    private String fechaHoraInicio;
    private String fechaHoraFin;
    private Long depositoOrigenId;
    private Long depositoDestinoId;
}
