package ar.edu.utn.frc.pedidos.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para representar un tramo de una ruta
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TramoDTO {
    private Long id;
    private Double origenLat;
    private Double origenLong;
    private Double destinoLat;
    private Double destinoLong;
    private String tipo; // origen-deposito, deposito-deposito, deposito-destino, origen-destino
    private String estado; // estimado, asignado, iniciado, finalizado
    private Double costoAproximado;
    private Double costoReal;
    private String fechaHoraInicio;
    private String fechaHoraFin;
    private Long idDepositoOrigen;
    private Long idDepositoDestino;
    private Long idCamion;
}
