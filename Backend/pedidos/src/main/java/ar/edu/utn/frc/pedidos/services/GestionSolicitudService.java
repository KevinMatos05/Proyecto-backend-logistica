package ar.edu.utn.frc.pedidos.services;

import ar.edu.utn.frc.pedidos.clients.LogisticaCiudadClient;
import ar.edu.utn.frc.pedidos.clients.LogisticaGeocodingClient;
import ar.edu.utn.frc.pedidos.dtos.EstimacionRutaDTO;
import ar.edu.utn.frc.pedidos.dtos.ProgramarSolicitudDTO;
import ar.edu.utn.frc.pedidos.entities.Solicitud;
import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;
import ar.edu.utn.frc.pedidos.repositories.SolicitudRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Servicio para gestión de estados de solicitudes
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GestionSolicitudService {

    private final SolicitudRepository solicitudRepository;
    private final ValidacionService validacionService;
    private final LogisticaService logisticaService;
    private final LogisticaCiudadClient ciudadClient;
    private final LogisticaGeocodingClient geocodingClient;

    /**
     * Programa una solicitud: agrega coordenadas (desde ciudades o directamente), 
     * calcula costos/tiempos con logística y cambia a estado PROGRAMADA
     */
    @SuppressWarnings("null")
    @Transactional
    public Solicitud programarSolicitud(Long solicitudId, ProgramarSolicitudDTO dto) throws ServiceException {
        log.info("Programando solicitud {} con {} depósitos intermedios", 
            solicitudId, dto.getDepositosIds() != null ? dto.getDepositosIds().size() : 0);
        
        Solicitud solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ServiceException("Solicitud no encontrada: " + solicitudId));
        
        // Validar que esté en estado BORRADOR
        if (solicitud.getEstado() != EstadoSolicitud.BORRADOR) {
            throw new ServiceException("Solo se pueden programar solicitudes en estado BORRADOR");
        }
        
        // OPCIÓN 1: Usar ciudades (preferido)
        if (dto.getCiudadOrigenId() != null && dto.getCiudadDestinoId() != null) {
            log.info("Programando con ciudades: Origen ID={}, Destino ID={}", 
                dto.getCiudadOrigenId(), dto.getCiudadDestinoId());
            
            // Obtener ciudades desde logística-service
            Map<String, Object> ciudadOrigen = ciudadClient.obtenerCiudadPorId(dto.getCiudadOrigenId());
            Map<String, Object> ciudadDestino = ciudadClient.obtenerCiudadPorId(dto.getCiudadDestinoId());
            
            // Extraer coordenadas
            solicitud.setCiudadOrigen((String) ciudadOrigen.get("nombre"));
            solicitud.setOrigenLatitud(((Number) ciudadOrigen.get("latitud")).doubleValue());
            solicitud.setOrigenLongitud(((Number) ciudadOrigen.get("longitud")).doubleValue());
            
            solicitud.setCiudadDestino((String) ciudadDestino.get("nombre"));
            solicitud.setDestinoLatitud(((Number) ciudadDestino.get("latitud")).doubleValue());
            solicitud.setDestinoLongitud(((Number) ciudadDestino.get("longitud")).doubleValue());
            
            log.info("Coordenadas obtenidas - Origen: {},{} ({}), Destino: {},{} ({})",
                solicitud.getOrigenLatitud(), solicitud.getOrigenLongitud(), solicitud.getCiudadOrigen(),
                solicitud.getDestinoLatitud(), solicitud.getDestinoLongitud(), solicitud.getCiudadDestino());
        }
        // OPCIÓN 2: Usar direcciones completas (geocodificar con Nominatim)
        else if (dto.getDireccionOrigen() != null && dto.getDireccionDestino() != null) {
            log.info("Programando con direcciones: Origen='{}', Destino='{}'", 
                dto.getDireccionOrigen(), dto.getDireccionDestino());
            
            // Geocodificar dirección de origen
            Map<String, Object> origenGeocoded = geocodingClient.geocodificarDireccion(dto.getDireccionOrigen());
            solicitud.setCiudadOrigen((String) origenGeocoded.get("ciudadNombre"));
            solicitud.setOrigenLatitud(((Number) origenGeocoded.get("latitud")).doubleValue());
            solicitud.setOrigenLongitud(((Number) origenGeocoded.get("longitud")).doubleValue());
            
            // Geocodificar dirección de destino
            Map<String, Object> destinoGeocoded = geocodingClient.geocodificarDireccion(dto.getDireccionDestino());
            solicitud.setCiudadDestino((String) destinoGeocoded.get("ciudadNombre"));
            solicitud.setDestinoLatitud(((Number) destinoGeocoded.get("latitud")).doubleValue());
            solicitud.setDestinoLongitud(((Number) destinoGeocoded.get("longitud")).doubleValue());
            
            log.info("Direcciones geocodificadas - Origen: {},{} ({}), Destino: {},{} ({})",
                solicitud.getOrigenLatitud(), solicitud.getOrigenLongitud(), solicitud.getCiudadOrigen(),
                solicitud.getDestinoLatitud(), solicitud.getDestinoLongitud(), solicitud.getCiudadDestino());
        }
        // OPCIÓN 3: Usar coordenadas directas (para casos especiales sin ciudad registrada)
        else if (dto.getOrigenLatitud() != null && dto.getOrigenLongitud() != null &&
                 dto.getDestinoLatitud() != null && dto.getDestinoLongitud() != null) {
            log.info("Programando con coordenadas directas");
            solicitud.setOrigenLatitud(dto.getOrigenLatitud());
            solicitud.setOrigenLongitud(dto.getOrigenLongitud());
            solicitud.setDestinoLatitud(dto.getDestinoLatitud());
            solicitud.setDestinoLongitud(dto.getDestinoLongitud());
        } else {
            throw new ServiceException("Debe proporcionar: ciudades (ciudadOrigenId/ciudadDestinoId), " +
                    "direcciones (direccionOrigen/direccionDestino) o coordenadas (latitud/longitud)");
        }
        
        // Calcular costo y tiempo usando el microservicio de logística (ÚNICA FUENTE DE VERDAD)
        // Si hay depósitos, usar el método que los soporta
        EstimacionRutaDTO estimacion;
        if (dto.getDepositosIds() != null && !dto.getDepositosIds().isEmpty()) {
            estimacion = logisticaService.obtenerEstimacionConDepositos(
                solicitud.getOrigenLatitud(), 
                solicitud.getOrigenLongitud(),
                solicitud.getDestinoLatitud(),
                solicitud.getDestinoLongitud(),
                dto.getDepositosIds()
            );
        } else {
            estimacion = logisticaService.obtenerEstimacion(
                solicitud.getOrigenLatitud(), 
                solicitud.getOrigenLongitud(),
                solicitud.getDestinoLatitud(),
                solicitud.getDestinoLongitud()
            );
        }
        
        solicitud.setCostoEstimado(estimacion.getCostoEstimado());
        solicitud.setTiempoEstimado(estimacion.getTiempoHoras());
        
        log.info("Estimación calculada por logística - Costo: ${}, Tiempo: {} horas, Distancia: {} km",
                estimacion.getCostoEstimado(), estimacion.getTiempoHoras(), estimacion.getDistanciaKm());
        
        // Asignar ruta si viene
        if (dto.getRutaId() != null) {
            solicitud.setIdRuta(dto.getRutaId());
        }
        
        // Cambiar estado a PROGRAMADA
        solicitud.setEstado(EstadoSolicitud.PROGRAMADA);
        
        // Cambiar estado del contenedor a EN_DEPOSITO (está en el depósito de origen)
        if (solicitud.getContenedor() != null) {
            solicitud.getContenedor().setEstado("EN_DEPOSITO");
            log.info("Contenedor {} cambiado a EN_DEPOSITO (solicitud programada)", 
                solicitud.getContenedor().getId());
        }
        
        Solicitud solicitudActualizada = solicitudRepository.save(solicitud);
        log.info("Solicitud {} programada exitosamente", solicitudId);
        
        return solicitudActualizada;
    }

    /**
     * Cambia el estado de una solicitud validando transiciones permitidas
     */
    @SuppressWarnings("null")
    @Transactional
    public Solicitud cambiarEstado(Long solicitudId, EstadoSolicitud nuevoEstado) throws ServiceException {
        log.info("Cambiando estado de solicitud {} a {}", solicitudId, nuevoEstado);
        
        Solicitud solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada: " + solicitudId));
        
        EstadoSolicitud estadoActual = solicitud.getEstado();
        
        // Validar transición
        validacionService.validarCambioEstado(estadoActual, nuevoEstado);
        
        // Cambiar estado
        solicitud.setEstado(nuevoEstado);
        
        Solicitud solicitudActualizada = solicitudRepository.save(solicitud);
        log.info("Estado de solicitud {} cambiado de {} a {}", 
                solicitudId, estadoActual, nuevoEstado);
        
        return solicitudActualizada;
    }

    /**
     * Registra el costo y tiempo real final de la solicitud
     */
    @SuppressWarnings("null")
    @Transactional
    public Solicitud registrarCostoTiempoReal(Long solicitudId, Double costoFinal, Double tiempoReal) {
        log.info("Registrando costo final ${} y tiempo real {} para solicitud {}", 
                costoFinal, tiempoReal, solicitudId);
        
        Solicitud solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada: " + solicitudId));
        
        solicitud.setCostoFinal(costoFinal);
        solicitud.setTiempoReal(tiempoReal);
        
        return solicitudRepository.save(solicitud);
    }
    /**
     * Obtiene rutas tentativas con tramos para una solicitud
     * ACTUALIZADO: Ahora usa heurística de Elipse de Eficiencia y devuelve OpcionRutaDTO completo
     */
    @SuppressWarnings("null")
    public List<ar.edu.utn.frc.pedidos.dtos.OpcionRutaDTO> obtenerRutasTentativas(Long solicitudId) throws ServiceException {
        log.info("Obteniendo rutas tentativas con HEURÍSTICA para solicitud {}", solicitudId);
        
        Solicitud solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ServiceException("Solicitud no encontrada: " + solicitudId));
        
        // Validar que tenga coordenadas
        if (solicitud.getOrigenLatitud() == null || solicitud.getOrigenLongitud() == null ||
            solicitud.getDestinoLatitud() == null || solicitud.getDestinoLongitud() == null) {
            throw new ServiceException("La solicitud debe tener coordenadas de origen y destino. Use /programacion primero.");
        }
        
        // Usar opciones estratégicas con heurística (incluye etiqueta, idsDepositos, etc.)
        List<ar.edu.utn.frc.pedidos.dtos.OpcionRutaDTO> opciones = logisticaService.obtenerOpcionesEstrategicas(
            solicitud.getOrigenLatitud(),
            solicitud.getOrigenLongitud(),
            solicitud.getDestinoLatitud(),
            solicitud.getDestinoLongitud()
        );
        
        log.info("HEURÍSTICA aplicada: {} rutas generadas para solicitud {}", opciones.size(), solicitudId);
        
        return opciones;
    }
    
    /**
     * Obtiene opciones estratégicas de ruta para una solicitud
     * Devuelve alternativas simplificadas: ruta directa vs rutas con depósitos
     */
    @SuppressWarnings("null")
    public List<ar.edu.utn.frc.pedidos.dtos.OpcionRutaDTO> obtenerOpcionesEstrategicas(Long solicitudId) throws ServiceException {
        log.info("Obteniendo opciones estratégicas para solicitud {}", solicitudId);
        
        Solicitud solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ServiceException("Solicitud no encontrada: " + solicitudId));
        
        // Validar que tenga coordenadas
        if (solicitud.getOrigenLatitud() == null || solicitud.getOrigenLongitud() == null ||
            solicitud.getDestinoLatitud() == null || solicitud.getDestinoLongitud() == null) {
            throw new ServiceException("La solicitud debe tener coordenadas de origen y destino. Use /programacion primero.");
        }
        
        // Consultar opciones estratégicas a logística
        List<ar.edu.utn.frc.pedidos.dtos.OpcionRutaDTO> opciones = logisticaService.obtenerOpcionesEstrategicas(
            solicitud.getOrigenLatitud(),
            solicitud.getOrigenLongitud(),
            solicitud.getDestinoLatitud(),
            solicitud.getDestinoLongitud()
        );
        
        log.info("Se obtuvieron {} opciones estratégicas para solicitud {}", opciones.size(), solicitudId);
        
        return opciones;
    }

    @SuppressWarnings("null")
    @Transactional
    public Solicitud asignarRuta(Long solicitudId, List<Long> depositosIntermedios) throws ServiceException {
        log.info("=== ASIGNAR RUTA A SOLICITUD ===");
        log.info("Solicitud ID: {}", solicitudId);
        log.info("Depósitos intermedios (ESTRATEGIA): {}", depositosIntermedios);
        log.info("Cantidad de depósitos: {}", depositosIntermedios != null ? depositosIntermedios.size() : 0);
        log.info("Tipo de ruta: {}", (depositosIntermedios == null || depositosIntermedios.isEmpty()) ? "DIRECTA" : "CON CONSOLIDACIÓN");
        
        Solicitud solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ServiceException("Solicitud no encontrada: " + solicitudId));
        
        // Validar que tenga coordenadas
        if (solicitud.getOrigenLatitud() == null || solicitud.getOrigenLongitud() == null ||
            solicitud.getDestinoLatitud() == null || solicitud.getDestinoLongitud() == null) {
            throw new ServiceException("La solicitud debe tener coordenadas antes de asignar una ruta");
        }
        
        // Crear la ruta REAL en logística con depósitos
        Long idRutaReal = logisticaService.crearRutaConDepositos(
            solicitud.getOrigenLatitud(),
            solicitud.getOrigenLongitud(),
            solicitud.getDestinoLatitud(),
            solicitud.getDestinoLongitud(),
            depositosIntermedios,
            solicitudId,
            solicitud.getContenedor() != null ? solicitud.getContenedor().getId() : null
        );
        
        log.info("Ruta materializada en logística con ID real: {}", idRutaReal);
        
        // Asignar el ID REAL de la ruta a la solicitud
        solicitud.setIdRuta(idRutaReal);
        
        // Cambiar estado a programada si estaba en borrador
        if (solicitud.getEstado() == EstadoSolicitud.BORRADOR) {
            solicitud.setEstado(EstadoSolicitud.PROGRAMADA);
        }
        
        Solicitud solicitudActualizada = solicitudRepository.save(solicitud);
        
        log.info("Solicitud {} actualizada con ruta real {}", solicitudId, idRutaReal);
        
        return solicitudActualizada;
    }
}
