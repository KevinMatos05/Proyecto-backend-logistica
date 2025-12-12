package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.clients.PedidosClient;
import ar.edu.utn.frc.logistica.entities.Camion;
import ar.edu.utn.frc.logistica.entities.Ruta;
import ar.edu.utn.frc.logistica.entities.Tramo;
import ar.edu.utn.frc.logistica.enums.EstadoTramo;
import ar.edu.utn.frc.logistica.repositories.CamionRepository;
import ar.edu.utn.frc.logistica.repositories.TramoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Servicio para gestión de estados y transiciones de tramos
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GestionTramoService {

    private final TramoRepository tramoRepository;
    private final CamionRepository camionRepository;
    private final CalculoCostoService calculoCostoService;
    private final EstimacionService estimacionService;
    private final PedidosClient pedidosClient;
    
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Asigna un camión a un tramo
     */
    @SuppressWarnings("null")
    @Transactional
    public Tramo asignarCamion(Long tramoId, Long camionId) {
        log.info("Asignando camión {} a tramo {}", camionId, tramoId);
        
        Tramo tramo = tramoRepository.findById(tramoId)
                .orElseThrow(() -> new RuntimeException("Tramo no encontrado: " + tramoId));
        
        Camion camion = camionRepository.findById(camionId)
                .orElseThrow(() -> new RuntimeException("Camión no encontrado: " + camionId));
        
        // Validar estado del tramo usando el Enum
        EstadoTramo estadoActual;
        try {
            estadoActual = EstadoTramo.valueOf(tramo.getEstado().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Estado del tramo no válido: " + tramo.getEstado());
        }
        
        if (!estadoActual.puedeTransicionarA(EstadoTramo.ASIGNADO)) {
            throw new RuntimeException("El tramo en estado " + estadoActual.getDescripcion() + 
                " no puede ser ASIGNADO. Solo se pueden asignar camiones a tramos en estado ESTIMADO");
        }
        
        // Validar disponibilidad del camión
        if (!Boolean.TRUE.equals(camion.getDisponibilidad())) {
            throw new RuntimeException("El camión no está disponible");
        }
        
        // ===== VALIDACIÓN DE CAPACIDAD DEL CAMIÓN =====
        // Obtener el contenedor asociado a esta ruta para verificar peso y volumen
        Ruta ruta = tramo.getRuta();
        if (ruta == null || ruta.getContenedorId() == null) {
            log.warn("⚠️ No se puede validar capacidad: tramo sin ruta o contenedor asociado. Se permite la asignación.");
            // No lanzar excepción, solo advertir y continuar
        } else {
            try {
                // Obtener datos de la carga desde el microservicio de pedidos
                var contenedorDTO = pedidosClient.obtenerContenedor(ruta.getContenedorId());
                
                if (contenedorDTO != null) {
                    Double pesoCarga = contenedorDTO.getPeso();
                    Double volumenCarga = contenedorDTO.getVolumen();
                    
                    log.info("🔍 Validando capacidad - Contenedor ID: {} | Carga: peso={} kg, volumen={} m³ | Camión {}: capacidadPeso={} kg, capacidadVolumen={} m³",
                            ruta.getContenedorId(), pesoCarga, volumenCarga, camion.getDominio(), camion.getCapacidadPeso(), camion.getCapacidadVolumen());
                    
                    // Validar capacidad de peso
                    if (pesoCarga != null && camion.getCapacidadPeso() != null) {
                        // Convertir a double para comparación segura
                        double capacidadPesoDouble = camion.getCapacidadPeso().doubleValue();
                        if (pesoCarga > capacidadPesoDouble) {
                            String errorMsg = String.format(
                                "❌ El camión %s (capacidad: %.0f kg) no puede transportar una carga de %.0f kg. Exceso: %.0f kg",
                                camion.getDominio(), capacidadPesoDouble, pesoCarga, pesoCarga - capacidadPesoDouble
                            );
                            log.error(errorMsg);
                            throw new RuntimeException(errorMsg);
                        }
                        log.info("✅ Validación de peso OK: {} kg <= {} kg", pesoCarga, capacidadPesoDouble);
                    }
                    
                    // Validar capacidad de volumen
                    if (volumenCarga != null && camion.getCapacidadVolumen() != null) {
                        // Convertir a double para comparación segura
                        double capacidadVolumenDouble = camion.getCapacidadVolumen().doubleValue();
                        if (volumenCarga > capacidadVolumenDouble) {
                            String errorMsg = String.format(
                                "❌ El camión %s (capacidad: %.0f m³) no puede transportar un volumen de %.0f m³. Exceso: %.0f m³",
                                camion.getDominio(), capacidadVolumenDouble, volumenCarga, volumenCarga - capacidadVolumenDouble
                            );
                            log.error(errorMsg);
                            throw new RuntimeException(errorMsg);
                        }
                        log.info("✅ Validación de volumen OK: {} m³ <= {} m³", volumenCarga, capacidadVolumenDouble);
                    }
                } else {
                    log.warn("⚠️ No se recibieron datos del contenedor ID: {}. Se permite la asignación sin validar capacidad.", ruta.getContenedorId());
                }
            } catch (RuntimeException e) {
                // Si la excepción es nuestra validación de capacidad, la re-lanzamos
                if (e.getMessage().contains("no puede transportar")) {
                    throw e;
                }
                // Si es error de comunicación con pedidos, advertir pero permitir la asignación
                log.error("⚠️ Error al consultar contenedor ID: {} desde pedidos-service: {}. Se permite la asignación sin validar capacidad.", 
                        ruta.getContenedorId(), e.getMessage());
            }
        }
        // ===== FIN VALIDACIÓN DE CAPACIDAD =====
        
        // Asignar camión
        tramo.setCamion(camion);
        tramo.setEstado(EstadoTramo.ASIGNADO.name());
        
        // Marcar camión como ocupado
        camion.setDisponibilidad(false);
        camionRepository.save(camion);
        
        Tramo tramoActualizado = tramoRepository.save(tramo);
        log.info("Camión {} asignado exitosamente a tramo {}", camionId, tramoId);
        
        // Notificar cambio de estado del contenedor a CARGADO
        if (tramo.getRuta() != null && tramo.getRuta().getContenedorId() != null) {
            Long contenedorId = tramo.getRuta().getContenedorId();
            log.info("📦 Notificando contenedor {} como CARGADO tras asignación de camión...", contenedorId);
            try {
                pedidosClient.notificarContenedorCargado(contenedorId);
                log.info("✅ Contenedor {} notificado como CARGADO", contenedorId);
            } catch (Exception e) {
                log.error("❌ Error al notificar contenedor {} como CARGADO: {}", 
                    contenedorId, e.getMessage(), e);
            }
        }
        
        return tramoActualizado;
    }

    /**
     * Inicia un tramo (transportista marca inicio de viaje)
     */
    @SuppressWarnings("null")
    @Transactional
    public Tramo iniciarTramo(Long tramoId) {
        log.info("Iniciando tramo {}", tramoId);
        
        Tramo tramo = tramoRepository.findById(tramoId)
                .orElseThrow(() -> new RuntimeException("Tramo no encontrado: " + tramoId));
        
        // Validar estado usando el Enum
        EstadoTramo estadoActual;
        try {
            estadoActual = EstadoTramo.valueOf(tramo.getEstado().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Estado del tramo no válido: " + tramo.getEstado());
        }
        
        if (!estadoActual.puedeTransicionarA(EstadoTramo.INICIADO)) {
            throw new RuntimeException("El tramo en estado " + estadoActual.getDescripcion() + 
                " no puede ser INICIADO. Solo se pueden iniciar tramos en estado ASIGNADO");
        }
        
        // Validar que tenga camión asignado
        if (tramo.getCamion() == null) {
            throw new RuntimeException("No hay camión asignado al tramo");
        }
        
        // Registrar inicio del tramo actual
        tramo.setEstado(EstadoTramo.INICIADO.name());
        tramo.setFechaHoraInicio(LocalDateTime.now().format(FORMATTER));
        
        // ⚠️ IMPORTANTE: Guardar PRIMERO el tramo actual para tener fechaHoraInicio disponible
        Tramo tramoActualizado = tramoRepository.save(tramo);
        log.info("Tramo {} iniciado a las {}", tramoId, tramo.getFechaHoraInicio());
        
        // 🕐 RECALCULAR COSTO DEL TRAMO ANTERIOR (si tiene depósito destino)
        // Ahora que el tramo actual tiene fechaHoraInicio, podemos calcular la estadía del anterior
        if (tramo.getDepositoOrigen() != null) {
            Ruta ruta = tramo.getRuta();
            if (ruta != null && ruta.getTramos() != null) {
                for (Tramo tramoAnterior : ruta.getTramos()) {
                    // Encontrar el tramo anterior que llegó a este depósito
                    if (tramoAnterior.getDepositoDestino() != null && 
                        tramoAnterior.getDepositoDestino().getId().equals(tramo.getDepositoOrigen().getId()) &&
                        EstadoTramo.FINALIZADO.name().equals(tramoAnterior.getEstado())) {
                        
                        log.info("⏱️ Recalculando costo del tramo {} con estadía en depósito {}",
                            tramoAnterior.getId(), tramo.getDepositoOrigen().getNombre());
                        
                        // Recalcular el costo real que ahora incluirá la estadía
                        Double distanciaAnterior = estimacionService.calcularDistancia(
                            tramoAnterior.getOrigenLat(), tramoAnterior.getOrigenLong(),
                            tramoAnterior.getDestinoLat(), tramoAnterior.getDestinoLong()
                        );
                        Double costoRealActualizado = calculoCostoService.calcularCostoReal(
                            tramoAnterior, distanciaAnterior, tramoAnterior.getCamion()
                        );
                        tramoAnterior.setCostoReal(costoRealActualizado);
                        tramoRepository.save(tramoAnterior);
                        
                        log.info("✅ Costo del tramo {} recalculado con estadía: ${}",
                            tramoAnterior.getId(), costoRealActualizado);
                        
                        break;
                    }
                }
            }
        }
        
        // Notificar a pedidos-service
        if (tramo.getRuta() != null && tramo.getRuta().getSolicitudId() != null) {
            Ruta ruta = tramo.getRuta();
            Long solicitudId = ruta.getSolicitudId();
            Long contenedorId = ruta.getContenedorId();
            
            log.info("📦 Datos de la ruta: rutaId={}, solicitudId={}, contenedorId={}", 
                ruta.getId(), solicitudId, contenedorId);
            
            // Verificar si este es el primer tramo que se inicia
            boolean esPrimerTramo = ruta.getTramos().stream()
                .filter(t -> EstadoTramo.INICIADO.name().equals(t.getEstado()) || 
                            EstadoTramo.FINALIZADO.name().equals(t.getEstado()))
                .count() == 1; // Solo este tramo está iniciado o finalizado
            
            if (esPrimerTramo) {
                log.info("🚀 Este es el PRIMER tramo de la ruta {}. Notificando inicio de solicitud...", 
                    ruta.getId());
                
                try {
                    // Notificar cambio de estado de solicitud solo en el primer tramo
                    pedidosClient.notificarInicioSolicitud(solicitudId);
                    log.info("✅ Solicitud {} notificada como EN_TRANSITO", solicitudId);
                } catch (Exception e) {
                    log.error("❌ Error al notificar inicio de solicitud {}: {}", 
                        solicitudId, e.getMessage(), e);
                }
            } else {
                log.info(" Tramo {} iniciado, no es el primero de la ruta {}.", 
                    tramoId, ruta.getId());
            }
            
            // SIEMPRE notificar cambio de estado del contenedor a EN_TRANSITO (en cualquier tramo)
            if (contenedorId != null) {
                log.info(" Notificando contenedor {} como EN_TRANSITO...", contenedorId);
                try {
                    pedidosClient.notificarInicioContenedor(contenedorId);
                    log.info(" Contenedor {} notificado como EN_TRANSITO", contenedorId);
                } catch (Exception e) {
                    log.error(" Error al notificar contenedor {} como EN_TRANSITO: {}", 
                        contenedorId, e.getMessage(), e);
                }
            } else {
                log.warn(" No hay contenedorId en la ruta {}. No se notifica contenedor.", ruta.getId());
            }
        }
        
        return tramoActualizado;
    }
    /**
     * Finaliza un tramo (transportista marca fin de viaje)
     */
    @SuppressWarnings("null")
    @Transactional
    public Tramo finalizarTramo(Long tramoId) {

        Tramo tramo = tramoRepository.findById(tramoId)
                .orElseThrow(() -> new RuntimeException("Tramo no encontrado: " + tramoId));
        
        // Validar estado usando el Enum
        EstadoTramo estadoActual;
        try {
            estadoActual = EstadoTramo.valueOf(tramo.getEstado().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Estado del tramo no válido: " + tramo.getEstado());
        }
        
        if (!estadoActual.puedeTransicionarA(EstadoTramo.FINALIZADO)) {
            throw new RuntimeException("El tramo en estado " + estadoActual.getDescripcion() + 
                " no puede ser FINALIZADO. Solo se pueden finalizar tramos en estado INICIADO");
        }
        
        // Validar que tenga fecha de inicio
        if (tramo.getFechaHoraInicio() == null) {
            throw new RuntimeException("El tramo no tiene fecha de inicio registrada");
        }
        
        // Registrar fin
        tramo.setEstado(EstadoTramo.FINALIZADO.name());
        String fechaFin = LocalDateTime.now().format(FORMATTER);
        tramo.setFechaHoraFin(fechaFin);
        
        // Si el tramo termina en un depósito, guardar la hora de llegada para calcular estadía después
        if (tramo.getDepositoDestino() != null) {
            tramo.setFechaHoraLlegadaDeposito(fechaFin);
            log.info("📍 Tramo {} llegó al depósito {} a las {}", 
                tramoId, tramo.getDepositoDestino().getNombre(), fechaFin);
        }
        
        // Calcular costo real del tramo
        Double distancia = estimacionService.calcularDistancia(
                tramo.getOrigenLat(), tramo.getOrigenLong(),
                tramo.getDestinoLat(), tramo.getDestinoLong()
        );
        
        Double costoReal = calculoCostoService.calcularCostoReal(tramo, distancia, tramo.getCamion());
        tramo.setCostoReal(costoReal);
        
        // Liberar camión
        Camion camion = tramo.getCamion();
        camion.setDisponibilidad(true);
        camionRepository.save(camion);
        
        Tramo tramoActualizado = tramoRepository.save(tramo);
        log.info("Tramo {} finalizado a las {} con costo real ${}", 
                tramoId, tramo.getFechaHoraFin(), costoReal);
        
        // Verificar si este es el último tramo de la ruta y notificar a pedidos-service
        if (tramo.getRuta() != null && tramo.getRuta().getSolicitudId() != null) {
            Ruta ruta = tramo.getRuta();
            Long solicitudId = ruta.getSolicitudId();
            Long contenedorId = ruta.getContenedorId();
            
            log.info("📦 Datos de la ruta: rutaId={}, solicitudId={}, contenedorId={}, cantidadTramos={}, cantidadDepositos={}", 
                ruta.getId(), solicitudId, contenedorId, ruta.getCantidadTramos(), ruta.getCantidadDepositos());
            
            // Verificar si TODOS los tramos de esta ruta están finalizados
            boolean todosFinalizados = ruta.getTramos().stream()
                .allMatch(t -> EstadoTramo.FINALIZADO.name().equals(t.getEstado()));
            
            if (todosFinalizados) {
                log.info("🏁 Todos los tramos de la ruta {} están finalizados. Notificando a pedidos-service...", 
                    ruta.getId());
                
                // Sumar costos y tiempos de TODOS los tramos
                Double costoTotal = ruta.getTramos().stream()
                    .map(Tramo::getCostoReal)
                    .filter(costo -> costo != null)
                    .reduce(0.0, Double::sum);
                
                Double tiempoTotal = ruta.getTramos().stream()
                    .filter(t -> t.getFechaHoraInicio() != null && t.getFechaHoraFin() != null)
                    .map(t -> {
                        Double tiempo = estimacionService.calcularTiempoReal(
                            t.getFechaHoraInicio(), 
                            t.getFechaHoraFin()
                        );
                        log.debug("Tramo {} - Inicio: {}, Fin: {}, Tiempo calculado: {} horas", 
                            t.getId(), t.getFechaHoraInicio(), t.getFechaHoraFin(), tiempo);
                        return tiempo;
                    })
                    .reduce(0.0, Double::sum);
                
                log.info("💰 Costo total: ${}, ⏱️ Tiempo total: {} horas ({} tramos)", 
                    costoTotal, tiempoTotal, ruta.getTramos().size());
                
                try {
                    // Notificar finalización de solicitud
                    pedidosClient.notificarFinalizacionSolicitud(solicitudId, costoTotal, tiempoTotal);
                    log.info("✅ Solicitud {} notificada como ENTREGADA", solicitudId);
                    
                    // Notificar finalización de contenedor si existe
                    if (contenedorId != null) {
                        log.info("📦 Notificando contenedor {} como ENTREGADO...", contenedorId);
                        pedidosClient.notificarFinalizacionContenedor(contenedorId);
                        log.info("✅ Contenedor {} notificado como ENTREGADO", contenedorId);
                    } else {
                        log.warn("⚠️ No hay contenedorId en la ruta {}. No se notifica contenedor.", ruta.getId());
                    }
                } catch (Exception e) {
                    log.error("❌ Error al notificar finalización de solicitud {}: {}", 
                        solicitudId, e.getMessage(), e);
                    // No lanzamos excepción para no afectar la finalización del tramo
                }
            } else {
                // Tramo finalizado pero hay más tramos pendientes
                log.info("ℹ️ Tramo {} finalizado, pero quedan tramos pendientes en la ruta {}.", 
                    tramoId, ruta.getId());
                
                // Si la ruta tiene depósitos, el contenedor debe pasar a EN_DEPOSITO
                if (contenedorId != null && ruta.getCantidadDepositos() != null && ruta.getCantidadDepositos() > 0) {
                    log.info("📦 La ruta tiene {} depósito(s). Notificando contenedor {} como EN_DEPOSITO...", 
                        ruta.getCantidadDepositos(), contenedorId);
                    try {
                        pedidosClient.notificarContenedorEnDeposito(contenedorId);
                        log.info("✅ Contenedor {} notificado como EN_DEPOSITO", contenedorId);
                    } catch (Exception e) {
                        log.error("❌ Error al notificar contenedor {} como EN_DEPOSITO: {}", 
                            contenedorId, e.getMessage(), e);
                    }
                } else {
                    log.info("ℹ️ La ruta no tiene depósitos intermedios. Contenedor permanece en su estado actual.");
                }
            }
        }
        
        return tramoActualizado;
    }

    /**
     * Calcula y actualiza el costo aproximado de un tramo
     */
    @SuppressWarnings("null")
    @Transactional
    public Tramo calcularCostoAproximado(Long tramoId) {
        Tramo tramo = tramoRepository.findById(tramoId)
                .orElseThrow(() -> new RuntimeException("Tramo no encontrado: " + tramoId));
        
        Double distancia = estimacionService.calcularDistancia(
                tramo.getOrigenLat(), tramo.getOrigenLong(),
                tramo.getDestinoLat(), tramo.getDestinoLong()
        );
        
        Double costoAproximado = calculoCostoService.calcularCostoAproximado(distancia, null, null);
        tramo.setCostoAproximado(costoAproximado);
        
        return tramoRepository.save(tramo);
    }
}
