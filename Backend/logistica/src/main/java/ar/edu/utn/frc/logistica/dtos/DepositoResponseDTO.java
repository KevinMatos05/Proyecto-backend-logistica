package ar.edu.utn.frc.logistica.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepositoResponseDTO {
    private Long id;
    private String nombre;
    private String direccion;
    private String latitud;
    private Double longitud;
    private Integer costoEstadiaDiario;
}
