package ar.edu.utn.frc.logistica.dtos;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearTramoDTO {
    
    @NotNull(message = "El ID de la ruta no puede ser nulo")
    private Long rutaId;
    
    private Long camionId;
    
    @NotNull(message = "La latitud de origen no puede ser nula")
    private Double origenLat;
    
    @NotNull(message = "La longitud de origen no puede ser nula")
    private Double origenLong;
    
    @NotNull(message = "La latitud de destino no puede ser nula")
    private Double destinoLat;
    
    @NotNull(message = "La longitud de destino no puede ser nula")
    private Double destinoLong;
    
    @NotNull(message = "El tipo de tramo no puede ser nulo")
    private String tipo;
    
    private String estado; // Por defecto: "estimado"
    
    private Double costoAproximado;
    
    private Long depositoOrigenId;
    
    private Long depositoDestinoId;
}
