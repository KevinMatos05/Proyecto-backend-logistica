package ar.edu.utn.frc.logistica.controllers;

import ar.edu.utn.frc.logistica.dtos.CrearTarifaDTO;
import ar.edu.utn.frc.logistica.dtos.TarifaResponseDTO;
import ar.edu.utn.frc.logistica.entities.Tarifa;
import ar.edu.utn.frc.logistica.mappers.LogisticaMapper;
import ar.edu.utn.frc.logistica.services.TarifaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/tarifas")
public class TarifaController {

    @Autowired
    private TarifaService tarifaService;

    @GetMapping
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<List<TarifaResponseDTO>> getAllTarifas() {
        List<TarifaResponseDTO> tarifas = tarifaService.findAll()
            .stream()
            .map(LogisticaMapper::toTarifaDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(tarifas);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<TarifaResponseDTO> getTarifaById(@PathVariable Long id) {
        Tarifa tarifa = tarifaService.findById(id);
        if (tarifa == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(LogisticaMapper.toTarifaDTO(tarifa));
    }

    @PostMapping
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<TarifaResponseDTO> createTarifa(@Valid @RequestBody CrearTarifaDTO dto) {
        Tarifa tarifa = LogisticaMapper.toTarifa(dto);
        Tarifa saved = tarifaService.save(tarifa);
        return ResponseEntity.ok(LogisticaMapper.toTarifaDTO(saved));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<TarifaResponseDTO> updateTarifa(@PathVariable Long id, @Valid @RequestBody CrearTarifaDTO dto) {
        Tarifa tarifa = LogisticaMapper.toTarifa(dto);
        tarifa.setId(id);
        Tarifa updated = tarifaService.save(tarifa);
        return ResponseEntity.ok(LogisticaMapper.toTarifaDTO(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<Void> deleteTarifa(@PathVariable Long id) {
        tarifaService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
