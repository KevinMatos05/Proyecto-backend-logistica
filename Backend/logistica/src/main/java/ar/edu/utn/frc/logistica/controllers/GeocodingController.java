package ar.edu.utn.frc.logistica.controllers;

import ar.edu.utn.frc.logistica.dtos.DireccionDTO;
import ar.edu.utn.frc.logistica.services.GeocodingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador para geocodificación de direcciones
 */
@Slf4j
@RestController
@RequestMapping("/api/geocoding")
@RequiredArgsConstructor
public class GeocodingController {

    private final GeocodingService geocodingService;
    
    /**
     * Geocodifica una dirección y retorna coordenadas + ciudad asignada
     * 
     * @param direccion Dirección completa (ej: "Av. Corrientes 1234, Buenos Aires")
     * @return DireccionDTO con coordenadas y ciudad más cercana
     */
    @GetMapping("/direccion")
    public ResponseEntity<DireccionDTO> geocodificar(@RequestParam String direccion) {
        log.info("REQUEST - Geocodificar dirección: {}", direccion);
        DireccionDTO resultado = geocodingService.geocodificarDireccion(direccion);
        log.info("RESPONSE - Coordenadas: ({}, {}), Ciudad: {}", 
                resultado.getLatitud(), 
                resultado.getLongitud(), 
                resultado.getCiudadNombre());
        return ResponseEntity.ok(resultado);
    }
}
