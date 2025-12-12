package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.clients.PedidosClient;
import ar.edu.utn.frc.logistica.dtos.CrearRutaConDepositosDTO;
import ar.edu.utn.frc.logistica.dtos.CrearRutaDesdeExternoDTO;
import ar.edu.utn.frc.logistica.entities.Deposito;
import ar.edu.utn.frc.logistica.entities.Ruta;
import ar.edu.utn.frc.logistica.entities.Tramo;
import ar.edu.utn.frc.logistica.enums.EstadoTramo;
import ar.edu.utn.frc.logistica.repositories.DepositoRepository;
import ar.edu.utn.frc.logistica.repositories.RutaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RutaService {

    private final RutaRepository rutaRepository;
    private final DepositoRepository depositoRepository;
    private final EstimacionService estimacionService;
    private final CalculoCostoService calculoCostoService;
    private final PedidosClient pedidosClient;
    
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public java.util.Map<String, Object> obtenerEstimacionSimple(
            Double latOrigen, Double lonOrigen,
            Double latDestino, Double lonDestino) {
        
        // Llamar a EstimacionService que ahora devuelve RutaCalculadaDTO con geometry
        var rutaCalculada = estimacionService.calcularRutaReal(lonOrigen, latOrigen, lonDestino, latDestino);
        
        return java.util.Map.of(
            "distanciaKm", rutaCalculada.getDistanciaKm(),
            "tiempoHoras", rutaCalculada.getTiempoHoras(),
            "costoEstimado", rutaCalculada.getCostoEstimado(),
            "geometry", rutaCalculada.getGeometry() != null ? rutaCalculada.getGeometry() : new java.util.HashMap<>()
        );
    }
    
    public java.util.List<ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO> generarOpcionesEstrategicas(
            Double latOrigen, Double lonOrigen,
            Double latDestino, Double lonDestino) {
        return estimacionService.generarOpcionesEstrategicas(lonOrigen, latOrigen, lonDestino, latDestino);
    }

    public Ruta findById(Long id) {
        return rutaRepository.findById(id).orElse(null);
    }

    public List<Ruta> findAll() {
        return rutaRepository.findAll();
    }

    @SuppressWarnings("null")
    public Ruta save(Ruta ruta) {
        return rutaRepository.save(ruta);
    }

    @SuppressWarnings("null")
    public void deleteById(Long id) {
        rutaRepository.deleteById(id);
    }
    
    /**
     * Crea una ruta completa con sus tramos desde un microservicio externo (pedidos)
     * Los tramos se crean en estado ESTIMADO y sin camión asignado
     */
    @SuppressWarnings("null")
    @Transactional
    public Ruta crearRutaConTramos(CrearRutaDesdeExternoDTO dto) {
        log.info("Creando ruta con {} tramos desde microservicio externo", dto.getTramos().size());
        
        // 🛑 VALIDACIÓN: Verificar que la solicitud no tenga ya una ruta asignada
        if (dto.getSolicitudId() != null) {
            // 1. Verificar en BD local si ya existe una ruta para esta solicitud
            if (rutaRepository.existsBySolicitudId(dto.getSolicitudId())) {
                java.util.Optional<Ruta> rutaExistente = rutaRepository.findBySolicitudId(dto.getSolicitudId());
                Long rutaId = rutaExistente.map(Ruta::getId).orElse(null);
                log.error("La solicitud {} ya tiene una ruta asignada (Ruta ID: {})", dto.getSolicitudId(), rutaId);
                throw new RuntimeException(
                    String.format("La solicitud %d ya tiene una ruta asignada (Ruta ID: %d). " +
                    "Para crear una nueva ruta, primero elimine la ruta existente usando: " +
                    "DELETE http://localhost:8081/api/rutas/solicitud/%d", 
                    dto.getSolicitudId(), rutaId, dto.getSolicitudId())
                );
            }
            
            // 2. Verificar el estado de la solicitud en pedidos-service
            try {
                java.util.Map<String, Object> solicitud = pedidosClient.obtenerSolicitud(dto.getSolicitudId());
                String estado = (String) solicitud.get("estado");
                
                if (!"PROGRAMADA".equals(estado)) {
                    log.error("La solicitud {} no está en estado PROGRAMADA (Estado actual: {})", 
                        dto.getSolicitudId(), estado);
                    throw new RuntimeException(
                        String.format("La solicitud %d no puede recibir una ruta. Estado actual: %s. " +
                                     "Solo las solicitudes en estado PROGRAMADA pueden tener una ruta asignada.", 
                        dto.getSolicitudId(), estado)
                    );
                }
                
                log.info("Solicitud {} validada correctamente. Estado: {}", dto.getSolicitudId(), estado);
            } catch (RuntimeException e) {
                // Si ya es una RuntimeException nuestra, la re-lanzamos
                if (e.getMessage().contains("no puede recibir una ruta")) {
                    throw e;
                }
                // Si es error de comunicación, logeamos y seguimos
                log.warn("No se pudo verificar estado de solicitud {} en pedidos-service: {}", 
                    dto.getSolicitudId(), e.getMessage());
            }
        }
        
        // Crear la ruta
        Ruta ruta = Ruta.builder()
            .cantidadTramos(dto.getTramos().size())
            .cantidadDepositos(0) // Por ahora sin depósitos
            .fechaCreacion(LocalDateTime.now().format(FORMATTER))
            .solicitudId(dto.getSolicitudId()) // Vincular con la solicitud de pedidos
            .tramos(new ArrayList<>())
            .build();
        
        // Crear los tramos
        for (CrearRutaDesdeExternoDTO.TramoExternoDTO tramoDTO : dto.getTramos()) {
            Tramo tramo = Tramo.builder()
                .origenLat(tramoDTO.getOrigenLat())
                .origenLong(tramoDTO.getOrigenLong())
                .destinoLat(tramoDTO.getDestinoLat())
                .destinoLong(tramoDTO.getDestinoLong())
                .tipo(tramoDTO.getTipo() != null ? tramoDTO.getTipo() : "origen-destino")
                .estado(EstadoTramo.ESTIMADO.name()) // Siempre inicia en ESTIMADO
                .costoAproximado(tramoDTO.getCostoAproximado())
                .ruta(ruta)
                .build();
            
            // Asignar depósitos si vienen
            if (tramoDTO.getDepositoOrigenId() != null) {
                Deposito depositoOrigen = depositoRepository.findById(tramoDTO.getDepositoOrigenId())
                    .orElseThrow(() -> new RuntimeException("Depósito origen no encontrado: " + tramoDTO.getDepositoOrigenId()));
                tramo.setDepositoOrigen(depositoOrigen);
                ruta.setCantidadDepositos(ruta.getCantidadDepositos() + 1);
            }
            
            if (tramoDTO.getDepositoDestinoId() != null) {
                Deposito depositoDestino = depositoRepository.findById(tramoDTO.getDepositoDestinoId())
                    .orElseThrow(() -> new RuntimeException("Depósito destino no encontrado: " + tramoDTO.getDepositoDestinoId()));
                tramo.setDepositoDestino(depositoDestino);
            }
            
            ruta.getTramos().add(tramo);
        }
        
        // Guardar la ruta con sus tramos (cascade)
        Ruta rutaGuardada = rutaRepository.save(ruta);
        
        log.info("Ruta creada con ID: {} y {} tramos en estado ESTIMADO", 
            rutaGuardada.getId(), rutaGuardada.getTramos().size());
        
        // ✅ Actualizar el estado de la solicitud a EN_TRANSITO
        if (dto.getSolicitudId() != null) {
            try {
                pedidosClient.actualizarEstadoSolicitud(dto.getSolicitudId(), "EN_TRANSITO");
                log.info("Solicitud {} actualizada a EN_TRANSITO exitosamente", dto.getSolicitudId());
            } catch (Exception e) {
                log.warn("No se pudo actualizar estado de solicitud {} a EN_TRANSITO: {}", 
                    dto.getSolicitudId(), e.getMessage());
            }
        }
        
        return rutaGuardada;
    }
    
    @SuppressWarnings("null")
    @Transactional
    public Ruta crearRutaConDepositos(CrearRutaConDepositosDTO dto) {
        log.info("Creando ruta con {} depósitos intermedios para solicitud {}", 
            dto.getDepositosIntermedios() != null ? dto.getDepositosIntermedios().size() : 0,
            dto.getSolicitudId());
        
        // 🛑 VALIDACIÓN: Verificar que la solicitud no tenga ya una ruta asignada
        if (dto.getSolicitudId() != null) {
            // 1. Verificar en BD local si ya existe una ruta para esta solicitud
            if (rutaRepository.existsBySolicitudId(dto.getSolicitudId())) {
                java.util.Optional<Ruta> rutaExistente = rutaRepository.findBySolicitudId(dto.getSolicitudId());
                Long rutaId = rutaExistente.map(Ruta::getId).orElse(null);
                log.error("La solicitud {} ya tiene una ruta asignada (Ruta ID: {})", dto.getSolicitudId(), rutaId);
                throw new RuntimeException(
                    String.format("La solicitud %d ya tiene una ruta asignada (Ruta ID: %d). " +
                    "Para crear una nueva ruta, primero elimine la ruta existente usando: " +
                    "DELETE http://localhost:8081/api/rutas/solicitud/%d", 
                    dto.getSolicitudId(), rutaId, dto.getSolicitudId())
                );
            }
            
            // 2. Verificar el estado de la solicitud en pedidos-service
            try {
                java.util.Map<String, Object> solicitud = pedidosClient.obtenerSolicitud(dto.getSolicitudId());
                String estado = (String) solicitud.get("estado");
                
                if (!"PROGRAMADA".equals(estado)) {
                    log.error("La solicitud {} no está en estado PROGRAMADA (Estado actual: {})", 
                        dto.getSolicitudId(), estado);
                    throw new RuntimeException(
                        String.format("La solicitud %d no puede recibir una ruta. Estado actual: %s. " +
                                     "Solo las solicitudes en estado PROGRAMADA pueden tener una ruta asignada.", 
                        dto.getSolicitudId(), estado)
                    );
                }
                
                log.info("Solicitud {} validada correctamente. Estado: {}", dto.getSolicitudId(), estado);
            } catch (RuntimeException e) {
                // Si ya es una RuntimeException nuestra, la re-lanzamos
                if (e.getMessage().contains("no puede recibir una ruta")) {
                    throw e;
                }
                // Si es error de comunicación, logeamos y seguimos
                log.warn("No se pudo verificar estado de solicitud {} en pedidos-service: {}", 
                    dto.getSolicitudId(), e.getMessage());
            }
        }
        
        // Construir lista de coordenadas: origen + depósitos + destino
        List<String> coordenadas = new ArrayList<>();
        coordenadas.add(String.format("%f,%f", dto.getOrigenLon(), dto.getOrigenLat()));
        
        List<Deposito> depositosOrdenados = new ArrayList<>();
        if (dto.getDepositosIntermedios() != null && !dto.getDepositosIntermedios().isEmpty()) {
            for (Long depositoId : dto.getDepositosIntermedios()) {
                Deposito deposito = depositoRepository.findById(depositoId)
                    .orElseThrow(() -> new RuntimeException("Depósito no encontrado: " + depositoId));
                depositosOrdenados.add(deposito);
                coordenadas.add(String.format("%f,%f", deposito.getLongitud(), Double.parseDouble(deposito.getLatitud())));
            }
        }
        
        coordenadas.add(String.format("%f,%f", dto.getDestinoLon(), dto.getDestinoLat()));
        
        log.info("Coordenadas para OSRM: {}", coordenadas);
        
        // Llamar a OSRM con múltiples waypoints
        List<EstimacionService.LegData> legs = estimacionService.calcularRutaConWaypoints(coordenadas);
        
        if (legs == null || legs.isEmpty()) {
            throw new RuntimeException("OSRM no devolvió legs para la ruta");
        }
        
        log.info("OSRM devolvió {} legs", legs.size());
        
        // Crear la ruta
        Ruta ruta = Ruta.builder()
            .cantidadTramos(legs.size())
            .cantidadDepositos(depositosOrdenados.size())
            .fechaCreacion(LocalDateTime.now().format(FORMATTER))
            .solicitudId(dto.getSolicitudId())
            .contenedorId(dto.getContenedorId())
            .tramos(new ArrayList<>())
            .build();
        
        // Crear un tramo por cada leg
        for (int i = 0; i < legs.size(); i++) {
            EstimacionService.LegData leg = legs.get(i);
            
            // Determinar tipo de tramo según posición
            String tipoTramo;
            Deposito depositoOrigen = null;
            Deposito depositoDestino = null;
            
            Double origenLat, origenLon, destinoLat, destinoLon;
            
            if (i == 0) {
                // Primer tramo: origen → primer depósito (o destino si no hay depósitos)
                origenLat = dto.getOrigenLat();
                origenLon = dto.getOrigenLon();
                
                if (!depositosOrdenados.isEmpty()) {
                    depositoDestino = depositosOrdenados.get(0);
                    destinoLat = Double.parseDouble(depositoDestino.getLatitud());
                    destinoLon = depositoDestino.getLongitud();
                    tipoTramo = "origen-deposito";
                } else {
                    destinoLat = dto.getDestinoLat();
                    destinoLon = dto.getDestinoLon();
                    tipoTramo = "origen-destino";
                }
            } else if (i == legs.size() - 1) {
                // Último tramo: último depósito → destino
                depositoOrigen = depositosOrdenados.get(i - 1);
                origenLat = Double.parseDouble(depositoOrigen.getLatitud());
                origenLon = depositoOrigen.getLongitud();
                destinoLat = dto.getDestinoLat();
                destinoLon = dto.getDestinoLon();
                tipoTramo = "deposito-destino";
            } else {
                // Tramo intermedio: depósito → depósito
                depositoOrigen = depositosOrdenados.get(i - 1);
                depositoDestino = depositosOrdenados.get(i);
                origenLat = Double.parseDouble(depositoOrigen.getLatitud());
                origenLon = depositoOrigen.getLongitud();
                destinoLat = Double.parseDouble(depositoDestino.getLatitud());
                destinoLon = depositoDestino.getLongitud();
                tipoTramo = "deposito-deposito";
            }
            
            // Calcular costo aproximado para este tramo
            Double distanciaKm = leg.getDistanciaMetros() / 1000.0;
            Double costoAproximado = calculoCostoService.calcularCostoAproximado(distanciaKm, null, null);
            
            Tramo tramo = Tramo.builder()
                .origenLat(origenLat)
                .origenLong(origenLon)
                .destinoLat(destinoLat)
                .destinoLong(destinoLon)
                .tipo(tipoTramo)
                .estado(EstadoTramo.ESTIMADO.name())
                .costoAproximado(costoAproximado)
                .depositoOrigen(depositoOrigen)
                .depositoDestino(depositoDestino)
                .ruta(ruta)
                .build();
            
            ruta.getTramos().add(tramo);
            
            log.info("Tramo {} creado: {} ({} km, ${}) - depOrigen: {}, depDestino: {}", 
                i + 1, tipoTramo, String.format("%.2f", distanciaKm), String.format("%.2f", costoAproximado),
                depositoOrigen != null ? depositoOrigen.getId() : "null",
                depositoDestino != null ? depositoDestino.getId() : "null");
        }
        
        // Guardar la ruta con sus tramos (cascade)
        Ruta rutaGuardada = rutaRepository.save(ruta);
        
        log.info("Ruta con depósitos creada con ID: {} y {} tramos", 
            rutaGuardada.getId(), rutaGuardada.getTramos().size());
        
        // ✅ Actualizar el estado de la solicitud a EN_TRANSITO
        if (dto.getSolicitudId() != null) {
            try {
                pedidosClient.actualizarEstadoSolicitud(dto.getSolicitudId(), "EN_TRANSITO");
                log.info("Solicitud {} actualizada a EN_TRANSITO exitosamente", dto.getSolicitudId());
            } catch (Exception e) {
                log.warn("No se pudo actualizar estado de solicitud {} a EN_TRANSITO: {}", 
                    dto.getSolicitudId(), e.getMessage());
            }
        }
        
        return rutaGuardada;
    }
    
    /**
     * MÉTODO TEMPORAL DE DESARROLLO
     * Elimina todas las rutas asociadas a una solicitud específica
     * Útil para limpiar rutas duplicadas durante desarrollo
     */
    @Transactional
    public int eliminarRutasPorSolicitud(Long solicitudId) {
        log.warn("=== ELIMINANDO RUTAS DE SOLICITUD {} ===", solicitudId);
        
        // Buscar todas las rutas para esta solicitud
        java.util.List<Ruta> rutas = rutaRepository.findAll().stream()
            .filter(r -> solicitudId.equals(r.getSolicitudId()))
            .collect(java.util.stream.Collectors.toList());
        
        int cantidadEliminada = rutas.size();
        
        for (Ruta ruta : rutas) {
            log.info("Eliminando ruta ID {} con {} tramos", ruta.getId(), ruta.getTramos().size());
            rutaRepository.delete(ruta);
        }
        
        log.info("Total de rutas eliminadas para solicitud {}: {}", solicitudId, cantidadEliminada);
        return cantidadEliminada;
    }
}

