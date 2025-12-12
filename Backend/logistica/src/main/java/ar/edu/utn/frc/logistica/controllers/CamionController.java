package ar.edu.utn.frc.logistica.controllers;

import ar.edu.utn.frc.logistica.dtos.CamionRequestDTO;
import ar.edu.utn.frc.logistica.dtos.CamionResponseDTO;
import ar.edu.utn.frc.logistica.entities.Camion;
import ar.edu.utn.frc.logistica.mappers.LogisticaMapper;
import ar.edu.utn.frc.logistica.services.CamionService;
import ar.edu.utn.frc.logistica.dtos.ValidacionCapacidadResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("api/camiones")
public class CamionController {

    @Autowired
    private CamionService camionService;

    @GetMapping
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<List<CamionResponseDTO>> getAllCamiones() {
        List<CamionResponseDTO> camiones = camionService.findAll()
            .stream()
            .map(LogisticaMapper::toCamionDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(camiones);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<CamionResponseDTO> getCamionById(@PathVariable Long id) {
        Camion camion = camionService.findById(id);
        if (camion == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(LogisticaMapper.toCamionDTO(camion));
    }

    @PostMapping
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<?> createCamion(@Valid @RequestBody CamionRequestDTO camionDTO) {
        try {
            Camion saved = camionService.createCamion(camionDTO);
            return ResponseEntity.ok(LogisticaMapper.toCamionDTO(saved));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                .body("Error al crear el camión: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<?> updateCamion(@PathVariable Long id, @Valid @RequestBody CamionRequestDTO camionDTO) {
        try {
            Camion updated = camionService.updateCamion(id, camionDTO);
            return ResponseEntity.ok(LogisticaMapper.toCamionDTO(updated));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                .body("Error al actualizar el camión: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<Void> deleteCamion(@PathVariable Long id) {
        camionService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
    
    @PostMapping("/{id}/validacion-capacidad")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<ValidacionCapacidadResponse> validarCapacidad(
            @PathVariable("id") Long camionId,
            @RequestBody ar.edu.utn.frc.logistica.dtos.ValidarCapacidadDTO dto) {
        ValidacionCapacidadResponse response = camionService.validarCapacidadDirecta(
            camionId, dto.getPeso(), dto.getVolumen());
        return ResponseEntity.ok(response);
    }
}
