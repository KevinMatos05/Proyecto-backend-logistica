package ar.edu.utn.frc.logistica.controllers;

import ar.edu.utn.frc.logistica.dtos.CiudadDTO;
import ar.edu.utn.frc.logistica.entities.Ciudad;
import ar.edu.utn.frc.logistica.services.CiudadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ciudades")
@RequiredArgsConstructor
public class CiudadController {

    private final CiudadService ciudadService;

    @GetMapping
    public ResponseEntity<List<CiudadDTO>> getAll() {
        List<CiudadDTO> ciudades = ciudadService.findAll().stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(ciudades);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CiudadDTO> getById(@PathVariable Long id) {
        Ciudad ciudad = ciudadService.findById(id);
        return ResponseEntity.ok(toDTO(ciudad));
    }
    
    @GetMapping("/nombre/{nombre}")
    public ResponseEntity<CiudadDTO> getByNombre(@PathVariable String nombre) {
        Ciudad ciudad = ciudadService.findByNombre(nombre);
        return ResponseEntity.ok(toDTO(ciudad));
    }

    @PostMapping
    public ResponseEntity<CiudadDTO> create(@RequestBody CiudadDTO dto) {
        Ciudad ciudad = toEntity(dto);
        Ciudad saved = ciudadService.save(ciudad);
        return ResponseEntity.ok(toDTO(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CiudadDTO> update(@PathVariable Long id, @RequestBody CiudadDTO dto) {
        Ciudad ciudad = toEntity(dto);
        Ciudad updated = ciudadService.update(id, ciudad);
        return ResponseEntity.ok(toDTO(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        ciudadService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private CiudadDTO toDTO(Ciudad ciudad) {
        return CiudadDTO.builder()
            .id(ciudad.getId())
            .nombre(ciudad.getNombre())
            .provincia(ciudad.getProvincia())
            .latitud(ciudad.getLatitud())
            .longitud(ciudad.getLongitud())
            .descripcion(ciudad.getDescripcion())
            .build();
    }

    private Ciudad toEntity(CiudadDTO dto) {
        return Ciudad.builder()
            .id(dto.getId())
            .nombre(dto.getNombre())
            .provincia(dto.getProvincia())
            .latitud(dto.getLatitud())
            .longitud(dto.getLongitud())
            .descripcion(dto.getDescripcion())
            .build();
    }
}
