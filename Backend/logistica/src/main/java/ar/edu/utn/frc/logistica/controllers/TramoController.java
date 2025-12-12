package ar.edu.utn.frc.logistica.controllers;

import ar.edu.utn.frc.logistica.dtos.TramoResponseDTO;
import ar.edu.utn.frc.logistica.entities.Tramo;
import ar.edu.utn.frc.logistica.mappers.LogisticaMapper;
import ar.edu.utn.frc.logistica.services.GestionTramoService;
import ar.edu.utn.frc.logistica.services.TramoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/tramos")
@RequiredArgsConstructor
@Tag(name = "Tramos", description = "APIs para gestión del ciclo de vida de tramos")
public class TramoController {

    private final TramoService tramoService;
    private final GestionTramoService gestionTramoService;

    // ========== Endpoints de Consulta ==========

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERADOR', 'TRANSPORTISTA')")
    @Operation(summary = "Listar todos los tramos", description = "Obtiene listado completo de tramos en el sistema")
    public ResponseEntity<List<TramoResponseDTO>> getAllTramos() {
        List<TramoResponseDTO> tramos = tramoService.findAll()
            .stream()
            .map(LogisticaMapper::toTramoDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(tramos);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERADOR', 'TRANSPORTISTA')")
    @Operation(summary = "Obtener tramo por ID", description = "Recupera un tramo específico con todos sus detalles")
    public ResponseEntity<TramoResponseDTO> getTramoById(@PathVariable Long id) {
        Tramo tramo = tramoService.findById(id);
        if (tramo == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(LogisticaMapper.toTramoDTO(tramo));
    }

    @GetMapping("/estado/{estado}")
    @Operation(summary = "Buscar tramos por estado", 
               description = "Filtra tramos según su estado: ESTIMADO, ASIGNADO, EN_TRANSITO, FINALIZADO")
    public ResponseEntity<List<TramoResponseDTO>> getTramosByEstado(@PathVariable String estado) {
        List<Tramo> tramos = tramoService.findAll().stream()
                .filter(t -> estado.equalsIgnoreCase(t.getEstado()))
                .collect(Collectors.toList());
        
        List<TramoResponseDTO> tramosDTO = tramos.stream()
                .map(LogisticaMapper::toTramoDTO)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(tramosDTO);
    }

    @GetMapping("/camion/{camionId}")
    @Operation(summary = "Buscar tramos por camión", description = "Obtiene todos los tramos asignados a un camión")
    public ResponseEntity<List<TramoResponseDTO>> getTramosByCamion(@PathVariable Long camionId) {
        List<Tramo> tramos = tramoService.findAll().stream()
                .filter(t -> t.getCamion() != null && t.getCamion().getId().equals(camionId))
                .collect(Collectors.toList());
        
        List<TramoResponseDTO> tramosDTO = tramos.stream()
                .map(LogisticaMapper::toTramoDTO)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(tramosDTO);
    }

    // ========== Endpoints de Acciones de Negocio ==========

    @PostMapping("/{tramoId}/asignacion-camion/{camionId}")
    @PreAuthorize("hasRole('OPERADOR')")
    @Operation(summary = "Asignar camión a tramo", 
               description = "Asigna un camión a un tramo en estado ESTIMADO. Transiciona el tramo a ASIGNADO")
    public ResponseEntity<TramoResponseDTO> asignarCamion(
            @PathVariable Long tramoId,
            @PathVariable Long camionId) {
        Tramo tramo = gestionTramoService.asignarCamion(tramoId, camionId);
        return ResponseEntity.ok(LogisticaMapper.toTramoDTO(tramo));
    }

    @PostMapping("/{tramoId}/inicio")
    @PreAuthorize("hasRole('TRANSPORTISTA')")
    @Operation(summary = "Iniciar tramo", 
               description = "El transportista marca el inicio del viaje. Transiciona de ASIGNADO a EN_TRANSITO")
    public ResponseEntity<TramoResponseDTO> iniciarTramo(@PathVariable Long tramoId) {
        Tramo tramo = gestionTramoService.iniciarTramo(tramoId);
        return ResponseEntity.ok(LogisticaMapper.toTramoDTO(tramo));
    }

    @PostMapping("/{tramoId}/finalizacion")
    @PreAuthorize("hasRole('TRANSPORTISTA')")
    @Operation(summary = "Finalizar tramo", 
               description = "El transportista marca el fin del viaje. Transiciona de EN_TRANSITO a FINALIZADO")
    public ResponseEntity<TramoResponseDTO> finalizarTramo(@PathVariable Long tramoId) {
        Tramo tramo = gestionTramoService.finalizarTramo(tramoId);
        return ResponseEntity.ok(LogisticaMapper.toTramoDTO(tramo));
    }
}
