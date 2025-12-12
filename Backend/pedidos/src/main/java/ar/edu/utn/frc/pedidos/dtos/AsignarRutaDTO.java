package ar.edu.utn.frc.pedidos.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO para asignar una ruta con depósitos intermedios a una solicitud
 * 
 * CONCEPTO CLAVE: La ruta NO existe todavía (su ID será generado al crearla).
 * Solo se envía la ESTRATEGIA elegida por el operador.
 * 
 * Ejemplo JSON para ruta directa (Opción 1):
 * {
 *   "depositosIntermedios": []  // Lista vacía = sin paradas
 * }
 * 
 * Ejemplo JSON para ruta con depósito (Opción 2 - Villa María ID 50):
 * {
 *   "depositosIntermedios": [50]  // Pasar por depósito ID 50
 * }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignarRutaDTO {
    
    /**
     * IDs de los depósitos intermedios en el orden que deben visitarse.
     * 
     * - Lista vacía [] = Ruta directa (sin depósitos)
     * - Lista con IDs = Ruta con consolidación en depósitos
     * 
     * IMPORTANTE: No se envía idRuta porque la ruta no existe todavía.
     * El backend creará la ruta REAL y le asignará un ID.
     */
    private List<Long> depositosIntermedios;
}
