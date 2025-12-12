package ar.edu.utn.frc.logistica.controllers;

import ar.edu.utn.frc.logistica.dtos.CrearRutaConDepositosDTO;
import ar.edu.utn.frc.logistica.dtos.RutaResponseDTO;
import ar.edu.utn.frc.logistica.entities.Ruta;
import ar.edu.utn.frc.logistica.mappers.LogisticaMapper;
import ar.edu.utn.frc.logistica.services.RutaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/rutas")
@Tag(name = "Rutas", description = "APIs para gestión de rutas de transporte")
public class RutaController {

    @Autowired
    private RutaService rutaService;

    /**
     * Obtener estimación de ruta simple (origen → destino)
     * Este endpoint es llamado por pedidos-service durante programación
     * Rol: SISTEMA (uso interno) - Público para comunicación entre microservicios
     * Para listar todas las rutas: requiere rol OPERADOR o TRANSPORTISTA
     */
    @GetMapping
    @Operation(summary = "Obtener estimación de ruta (INTERNO) o Listar Rutas", 
               description = "Si se envían parámetros, devuelve estimación. Si no, lista todas las rutas.")
    public ResponseEntity<?> obtenerRutas(
            @RequestParam(required = false) Double lonOrigen,
            @RequestParam(required = false) Double latOrigen,
            @RequestParam(required = false) Double lonDestino,
            @RequestParam(required = false) Double latDestino) {
        
        if (lonOrigen != null && latOrigen != null && lonDestino != null && latDestino != null) {
            log.info("=== ESTIMACIÓN DE RUTA ===");
            log.info("Origen: {}, {}", latOrigen, lonOrigen);
            log.info("Destino: {}, {}", latDestino, lonDestino);
            
            try {
                var estimacion = rutaService.obtenerEstimacionSimple(
                    latOrigen, lonOrigen, latDestino, lonDestino);
                
                log.info("Estimación calculada: distancia={} km, tiempo={} h, costo=${}", 
                    estimacion.get("distanciaKm"), estimacion.get("tiempoHoras"), estimacion.get("costoEstimado"));
                
                // Devolver como lista con un solo elemento (compatibilidad con pedidos-service)
                return ResponseEntity.ok(java.util.List.of(estimacion));
            } catch (Exception e) {
                log.error("Error al calcular estimación: {}", e.getMessage(), e);
                return ResponseEntity.status(500).body("Error al calcular estimación: " + e.getMessage());
            }
        } else {
            log.info("=== LISTAR TODAS LAS RUTAS ===");
            java.util.List<Ruta> rutas = rutaService.findAll();
            return ResponseEntity.ok(rutas.stream()
                .map(LogisticaMapper::toRutaDTO)
                .collect(java.util.stream.Collectors.toList()));
        }
    }

    /**
     * Obtener ruta por ID con todos sus tramos
     * Rol: OPERADOR/TRANSPORTISTA
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERADOR', 'TRANSPORTISTA')")
    @Operation(summary = "Obtener ruta por ID", description = "Recupera una ruta específica con todos sus tramos")
    public ResponseEntity<RutaResponseDTO> getRutaById(@PathVariable Long id) {
        Ruta ruta = rutaService.findById(id);
        if (ruta == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(LogisticaMapper.toRutaDTO(ruta));
    }
    
    /**
     * Obtener opciones estratégicas de ruta para el operador
     * Devuelve alternativas de negocio: ruta directa vs rutas con depósitos
     * Rol: Público - Usado por pedidos-service para mostrar opciones al cliente
     */
    @GetMapping("/opciones-estrategicas")
    @Operation(summary = "Obtener opciones estratégicas de ruta", 
               description = "Genera alternativas de negocio: ruta directa vs rutas pasando por depósitos. Devuelve un resumen simplificado para toma de decisiones. Público para comunicación entre microservicios.")
    public ResponseEntity<java.util.List<ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO>> obtenerOpcionesEstrategicas(
            @RequestParam Double lonOrigen,
            @RequestParam Double latOrigen,
            @RequestParam Double lonDestino,
            @RequestParam Double latDestino) {
        
        log.info("=== SOLICITUD DE OPCIONES ESTRATÉGICAS ===");
        log.info("Origen: {}, {}", latOrigen, lonOrigen);
        log.info("Destino: {}, {}", latDestino, lonDestino);
        
        try {
            java.util.List<ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO> opciones = 
                rutaService.generarOpcionesEstrategicas(latOrigen, lonOrigen, latDestino, lonDestino);
            
            log.info("Opciones estratégicas generadas: {}", opciones.size());
            
            return ResponseEntity.ok(opciones);
            
        } catch (Exception e) {
            log.error("Error al generar opciones estratégicas: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(java.util.Collections.emptyList());
        }
    }
    
    /**
     * Crea una ruta con depósitos intermedios
     * Este endpoint es llamado AUTOMÁTICAMENTE por pedidos-service
     * NO debe ser llamado manualmente
     * Rol: SISTEMA (uso interno) - Público para comunicación entre microservicios
     */
    @PostMapping("/creacion-con-depositos")
    @Operation(summary = "Crear ruta con depósitos (INTERNO)", 
               description = "Uso interno del sistema. Crea una ruta multi-tramo pasando por depósitos intermedios. Llamado automáticamente por pedidos-service.")
    public ResponseEntity<RutaResponseDTO> crearRutaConDepositos(@Valid @RequestBody CrearRutaConDepositosDTO dto) {
        log.info("=== CREAR RUTA CON DEPÓSITOS (LOGISTICA) ===");
        log.info("DTO recibido: {}", dto);
        log.info("Solicitud ID: {}", dto.getSolicitudId());
        log.info("Origen: {}, {}", dto.getOrigenLat(), dto.getOrigenLon());
        log.info("Destino: {}, {}", dto.getDestinoLat(), dto.getDestinoLon());
        log.info("Depósitos intermedios: {}", dto.getDepositosIntermedios());
        log.info("Cantidad de depósitos: {}", dto.getDepositosIntermedios() != null ? dto.getDepositosIntermedios().size() : 0);
        
        Ruta rutaCreada = rutaService.crearRutaConDepositos(dto);
        RutaResponseDTO response = LogisticaMapper.toRutaDTO(rutaCreada);
        
        log.info("Ruta con depósitos creada exitosamente con ID: {} y {} tramos", 
            rutaCreada.getId(), rutaCreada.getTramos().size());
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * ENDPOINT TEMPORAL DE DESARROLLO
     * Elimina todas las rutas asociadas a una solicitud específica
     * USAR SOLO PARA DESARROLLO/DEBUG
     * Rol: OPERADOR (solo para desarrollo/pruebas)
     */
    @DeleteMapping("/solicitud/{solicitudId}")
    @PreAuthorize("hasRole('OPERADOR')")
    @Operation(summary = "Eliminar rutas de una solicitud (DESARROLLO)", 
               description = "SOLO PARA DESARROLLO. Elimina todas las rutas asociadas a una solicitud para poder crear una nueva.")
    public ResponseEntity<?> eliminarRutasPorSolicitud(@PathVariable Long solicitudId) {
        log.warn("=== ELIMINANDO RUTAS DE SOLICITUD {} (DESARROLLO) ===", solicitudId);
        
        try {
            int rutasEliminadas = rutaService.eliminarRutasPorSolicitud(solicitudId);
            log.info("Rutas eliminadas para solicitud {}: {}", solicitudId, rutasEliminadas);
            
            return ResponseEntity.ok(java.util.Map.of(
                "mensaje", "Rutas eliminadas exitosamente",
                "solicitudId", solicitudId,
                "rutasEliminadas", rutasEliminadas
            ));
        } catch (Exception e) {
            log.error("Error al eliminar rutas de solicitud {}: {}", solicitudId, e.getMessage());
            return ResponseEntity.status(500).body(java.util.Map.of(
                "error", "Error al eliminar rutas: " + e.getMessage()
            ));
        }
    }
}
