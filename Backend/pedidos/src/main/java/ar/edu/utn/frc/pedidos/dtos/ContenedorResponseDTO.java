package ar.edu.utn.frc.pedidos.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ContenedorResponseDTO {
    private Long id;
    private String identificacionUnica;
    private Double peso;
    private Double volumen;
    private String estado;
}
