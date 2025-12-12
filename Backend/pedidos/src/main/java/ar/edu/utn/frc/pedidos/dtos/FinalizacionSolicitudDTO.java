package ar.edu.utn.frc.pedidos.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para recibir la notificación de finalización desde logística
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinalizacionSolicitudDTO {
    private Double costoFinal;
    private Double tiempoReal;
}
