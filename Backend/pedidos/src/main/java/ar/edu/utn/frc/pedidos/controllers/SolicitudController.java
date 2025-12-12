package ar.edu.utn.frc.pedidos.controllers;

import ar.edu.utn.frc.pedidos.dtos.AsignarRutaDTO;
import ar.edu.utn.frc.pedidos.dtos.CrearSolicitudDTO;
import ar.edu.utn.frc.pedidos.dtos.FinalizacionSolicitudDTO;
import ar.edu.utn.frc.pedidos.dtos.ProgramarSolicitudDTO;
import ar.edu.utn.frc.pedidos.dtos.SolicitudResponseDTO;
import ar.edu.utn.frc.pedidos.entities.Solicitud;
import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;
import ar.edu.utn.frc.pedidos.mappers.EntityMapper;
import ar.edu.utn.frc.pedidos.services.GestionSolicitudService;
import ar.edu.utn.frc.pedidos.services.ServiceException;
import ar.edu.utn.frc.pedidos.services.SolicitudService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/solicitudes")
@RequiredArgsConstructor
@Tag(name = "Solicitudes", description = "Gestión de solicitudes de pedido")
public class SolicitudController {

    private final SolicitudService service;
    private final GestionSolicitudService gestionService;

    @GetMapping
    @PreAuthorize("hasAnyRole('CLIENTE', 'OPERADOR')")
    public ResponseEntity<List<SolicitudResponseDTO>> getAll() {
        List<SolicitudResponseDTO> solicitudes = service.getAll()
                .stream()
                .map(EntityMapper::toSolicitudDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(solicitudes);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENTE', 'OPERADOR')")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        try {
            SolicitudResponseDTO solicitud = EntityMapper.toSolicitudDTO(service.getById(id));
            return ResponseEntity.ok(solicitud);
        } catch (ServiceException e) {
            return ResponseEntity.notFound().header("Error-Message", e.getMessage()).build();
        }
    }

    /**
     * Consultar solo el estado de una solicitud
     * Rol: CLIENTE/OPERADOR
     */
    @GetMapping("/{id}/estado-consulta")
    @PreAuthorize("hasAnyRole('CLIENTE', 'OPERADOR')")
    @Operation(summary = "Consultar estado de solicitud", 
               description = "Obtiene únicamente el estado actual de la solicitud")
    public ResponseEntity<?> consultarEstado(@PathVariable Long id) {
        try {
            Solicitud solicitud = service.getById(id);
            return ResponseEntity.ok(java.util.Map.of(
                "estado", solicitud.getEstado().toString()
            ));
        } catch (ServiceException e) {
            return ResponseEntity.status(404).body(java.util.Map.of(
                "error", e.getMessage()
            ));
        }
    }

    /**
     * Crear una nueva solicitud
     * Rol: CLIENTE/OPERADOR
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('CLIENTE', 'OPERADOR')")
    public ResponseEntity<?> crearSolicitud(@Valid @RequestBody CrearSolicitudDTO dto) {
        try {
            SolicitudResponseDTO solicitud = EntityMapper.toSolicitudDTO(service.crearSolicitud(dto));
            return ResponseEntity.ok(solicitud);
        } catch (ServiceException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Programa una solicitud: agrega coordenadas, costos/tiempos
     * Cambia de BORRADOR a PROGRAMADA
     * Rol: CLIENTE/OPERADOR (el cliente puede programar su propia solicitud)
     */
    @PutMapping("/{solicitudId}/programacion")
    @PreAuthorize("hasAnyRole('CLIENTE', 'OPERADOR')")
    public ResponseEntity<?> programarSolicitud(
            @PathVariable Long solicitudId,
            @RequestBody ProgramarSolicitudDTO dto) {
        try {
            Solicitud solicitud = gestionService.programarSolicitud(solicitudId, dto);
            return ResponseEntity.ok(EntityMapper.toSolicitudDTO(solicitud));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Asigna una ruta a la solicitud con depósitos intermedios opcionales
     * Rol: OPERADOR
     */
    @PutMapping("/{solicitudId}/asignacion-ruta")
    @PreAuthorize("hasRole('OPERADOR')")
    @Operation(summary = "Asignar ruta a solicitud",
               description = "Crea la ruta REAL en logística según la estrategia elegida (depósitos intermedios). " +
                           "Ejemplo JSON ruta directa: {\"depositosIntermedios\": []}. " +
                           "Ejemplo JSON con depósito: {\"depositosIntermedios\": [50]}")
    public ResponseEntity<?> asignarRuta(
            @PathVariable Long solicitudId, 
            @RequestBody AsignarRutaDTO asignarRutaDTO) {
        try {
            // El idSolicitud viene del path, la estrategia del body
            Solicitud solicitud = gestionService.asignarRuta(
                solicitudId, 
                asignarRutaDTO.getDepositosIntermedios()
            );
            return ResponseEntity.ok(EntityMapper.toSolicitudDTO(solicitud));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Finaliza una solicitud registrando el costo y tiempo real final
     * Este endpoint es llamado AUTOMÁTICAMENTE por logistica-service al finalizar el último tramo
     * NO debe ser llamado manualmente
     * Rol: SISTEMA (uso interno) - Público para comunicación entre microservicios
     */
    @PutMapping("/{solicitudId}/finalizacion")
    @Operation(summary = "Finalizar solicitud (INTERNO)", 
               description = "Uso interno del sistema. Registra el costo y tiempo final real, cambia estado a ENTREGADA. Llamado automáticamente por logistica-service.")
    public ResponseEntity<?> finalizarSolicitud(
            @PathVariable Long solicitudId,
            @RequestBody FinalizacionSolicitudDTO dto) {
        try {
            Solicitud solicitud = gestionService.registrarCostoTiempoReal(
                solicitudId, dto.getCostoFinal(), dto.getTiempoReal());
            // Cambiar estado a ENTREGADA
            solicitud = gestionService.cambiarEstado(solicitudId, EstadoSolicitud.ENTREGADA);
            return ResponseEntity.ok(EntityMapper.toSolicitudDTO(solicitud));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Consulta rutas tentativas para una solicitud
     * Endpoint UNIFICADO que combina rutas tentativas con opciones estratégicas
     * Devuelve opciones de ruta con etiquetas, depósitos, costos y tiempos estimados
     * Rol: OPERADOR/ADMINISTRADOR/CLIENTE
     * 
     * @param solicitudId ID de la solicitud
     * @return Lista de opciones de ruta con toda la información (etiqueta, idsDepositos, geometry, etc.)
     */
    @GetMapping("/{solicitudId}/rutas-tentativas")
    @PreAuthorize("hasAnyRole('CLIENTE', 'OPERADOR')")
    @Operation(summary = "Consultar rutas tentativas (opciones estratégicas)", 
               description = "Endpoint unificado que obtiene alternativas de ruta con etiquetas (Mejor Precio 💰, Más Rápida ⚡), IDs de depósitos, costos, tiempos y geometría. Ideal para toma de decisiones y visualización en mapa.")
    public ResponseEntity<?> obtenerRutasTentativas(@PathVariable Long solicitudId) {
        try {
            List<ar.edu.utn.frc.pedidos.dtos.OpcionRutaDTO> opciones = gestionService.obtenerRutasTentativas(solicitudId);
            return ResponseEntity.ok(opciones);
        } catch (ServiceException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Cambia el estado de una solicitud (INTERNO)
     * Este endpoint es llamado automáticamente por logistica-service
     * Rol: SISTEMA (uso interno) - Público para comunicación entre microservicios
     */
    @PutMapping("/{id}/estado")
    @Operation(summary = "Cambiar estado de solicitud (INTERNO)", 
               description = "Uso interno del sistema. Llamado automáticamente por logistica-service al iniciar/finalizar tramos.")
    public ResponseEntity<?> cambiarEstado(
            @PathVariable Long id,
            @RequestBody java.util.Map<String, String> body) {
        try {
            String estadoStr = body.get("estado");
            if (estadoStr == null) {
                return ResponseEntity.badRequest().body("Campo 'estado' requerido");
            }
            
            EstadoSolicitud nuevoEstado = EstadoSolicitud.valueOf(estadoStr.toUpperCase());
            Solicitud solicitud = gestionService.cambiarEstado(id, nuevoEstado);
            return ResponseEntity.ok(EntityMapper.toSolicitudDTO(solicitud));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Estado inválido: " + body.get("estado"));
        } catch (ServiceException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Endpoint de seguimiento para clientes
     * Consulta el estado actual de la solicitud
     * Rol: CLIENTE/OPERADOR
     */
    @GetMapping("/seguimiento/{numeroSolicitud}")
    @PreAuthorize("hasAnyRole('CLIENTE', 'OPERADOR')")
    public ResponseEntity<?> seguimiento(@PathVariable String numeroSolicitud) {
        try {
            Solicitud solicitud = service.getByNumeroSolicitud(numeroSolicitud);
            return ResponseEntity.ok(EntityMapper.toSolicitudDTO(solicitud));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
