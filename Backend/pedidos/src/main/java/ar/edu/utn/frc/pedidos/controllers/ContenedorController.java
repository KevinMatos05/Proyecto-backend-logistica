package ar.edu.utn.frc.pedidos.controllers;

import ar.edu.utn.frc.pedidos.dtos.ContenedorEstadoDTO;
import ar.edu.utn.frc.pedidos.dtos.ContenedorPendienteDTO;
import ar.edu.utn.frc.pedidos.dtos.ContenedorResponseDTO;
import ar.edu.utn.frc.pedidos.dtos.CrearContenedorDTO;
import ar.edu.utn.frc.pedidos.entities.Contenedor;
import ar.edu.utn.frc.pedidos.mappers.EntityMapper;
import ar.edu.utn.frc.pedidos.services.ContenedorService;
import ar.edu.utn.frc.pedidos.services.ServiceException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/contenedores")
@RequiredArgsConstructor
@Tag(name = "Contenedores", description = "Gestión de contenedores")
public class ContenedorController {

    private final ContenedorService service;

    @GetMapping
    public ResponseEntity<List<ContenedorResponseDTO>> getAll() {
        List<ContenedorResponseDTO> contenedores = service.getAll()
            .stream()
            .map(EntityMapper::toContenedorDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(contenedores);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        try {
            Contenedor contenedor = service.getById(id);
            return ResponseEntity.ok(EntityMapper.toContenedorDTO(contenedor));
        } catch (ServiceException e) {
            return ResponseEntity.notFound().header("Error-Message", e.getMessage()).build();
        }
    }

    /**
     * Consultar solo el estado de un contenedor por ID
     * Rol: CLIENTE/OPERADOR
     */
    @GetMapping("/{id}/estado-consulta")
    @Operation(summary = "Consultar estado de contenedor por ID", 
               description = "Obtiene únicamente el estado actual del contenedor")
    public ResponseEntity<?> consultarEstadoPorId(@PathVariable Long id) {
        try {
            Contenedor contenedor = service.getById(id);
            return ResponseEntity.ok(java.util.Map.of(
                "estado", contenedor.getEstado()
            ));
        } catch (ServiceException e) {
            return ResponseEntity.status(404).body(java.util.Map.of(
                "error", e.getMessage()
            ));
        }
    }

    @PostMapping
    public ResponseEntity<ContenedorResponseDTO> create(@Valid @RequestBody CrearContenedorDTO dto) {
        Contenedor contenedor = EntityMapper.toContenedor(dto);
        Contenedor created = service.create(contenedor);
        return ResponseEntity.ok(EntityMapper.toContenedorDTO(created));
    }

    /**
     * Cambia el estado de un contenedor
     * Este endpoint es llamado AUTOMÁTICAMENTE por logistica-service
     * NO debe ser llamado manualmente
     * Rol: SISTEMA (uso interno)
     */
    @PutMapping("/{id}/estado")
    @Operation(summary = "Cambiar estado de contenedor (INTERNO)", 
               description = "Uso interno del sistema. Cambia el estado del contenedor. Llamado automáticamente por logistica-service.")
    public ResponseEntity<?> cambiarEstado(
            @PathVariable Long id, 
            @RequestBody java.util.Map<String, String> body) {
        try {
            String nuevoEstado = body.get("estado");
            if (nuevoEstado == null || nuevoEstado.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("El estado es requerido");
            }
            
            Contenedor contenedor = service.cambiarEstado(id, nuevoEstado);
            return ResponseEntity.ok(EntityMapper.toContenedorDTO(contenedor));
        } catch (ServiceException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Consulta el estado de un contenedor por su identificación única
     * Incluye información de la solicitud activa si existe
     * Rol: CLIENTE/OPERADOR
     */
    @GetMapping("/estado/{identificacionUnica}")
    @Operation(summary = "Consultar estado de contenedor", 
               description = "Obtiene el estado actual del contenedor y su solicitud activa")
    public ResponseEntity<?> getEstado(@PathVariable String identificacionUnica) {
        try {
            ContenedorEstadoDTO estado = service.getEstadoContenedor(identificacionUnica);
            return ResponseEntity.ok(estado);
        } catch (ServiceException e) {
            return ResponseEntity.notFound().header("Error-Message", e.getMessage()).build();
        }
    }

    /**
     * Consulta todos los contenedores pendientes de entrega (no ENTREGADO)
     * con filtro opcional por estado de contenedor
     * Rol: OPERADOR únicamente
     * 
     * @param estado Filtro opcional: EN_DEPOSITO, CARGADO, EN_TRANSITO
     * @return Lista de contenedores con ubicación actual, estado de solicitud y datos del cliente
     */
    @GetMapping("/pendientes")
    @Operation(summary = "Consultar contenedores pendientes de entrega (OPERADOR)", 
               description = "Lista todos los contenedores con solicitudes activas y su ubicación actual en tiempo real")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<List<ContenedorPendienteDTO>> getPendientes(
            @RequestParam(required = false) String estado) {
        List<ContenedorPendienteDTO> pendientes = service.getContenedoresPendientes(estado);
        return ResponseEntity.ok(pendientes);
    }
}
