package ar.edu.utn.frc.logistica.dtos;

import ar.edu.utn.frc.logistica.interfaces.IContenedor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para recibir información de contenedor desde el microservicio de pedidos
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContenedorExternoDTO implements IContenedor {
    private Long id;
    private String tipo;
    private Double peso;
    private Double volumen;
    private String descripcionCarga;
    private Boolean refrigerado;
    private Boolean peligroso;
    
    @Override
    public String getIdentificacion() {
        return id != null ? "EXT-" + id : "DESCONOCIDO";
    }
}
