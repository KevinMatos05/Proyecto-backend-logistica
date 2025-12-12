package ar.edu.utn.frc.pedidos.services;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ar.edu.utn.frc.pedidos.dtos.ContenedorEstadoDTO;
import ar.edu.utn.frc.pedidos.dtos.ContenedorPendienteDTO;
import ar.edu.utn.frc.pedidos.entities.Cliente;
import ar.edu.utn.frc.pedidos.entities.Contenedor;
import ar.edu.utn.frc.pedidos.entities.Solicitud;
import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;
import ar.edu.utn.frc.pedidos.repositories.ContenedorRepository;
import ar.edu.utn.frc.pedidos.repositories.SolicitudRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class ContenedorService {

    private final ContenedorRepository repo;
    private final SolicitudRepository solicitudRepository;

    public List<Contenedor> getAll() {
        return repo.findAll();
    }

    @SuppressWarnings("null")
    public Contenedor getById(Long id) throws ServiceException {
        return repo.findById(id)
                .orElseThrow(() -> new ServiceException("Contenedor no encontrado"));
    }

    @SuppressWarnings("null")
    public Contenedor create(Contenedor c) {
        return repo.save(c);
    }

    /**
     * Cambia el estado de un contenedor
     * Llamado automáticamente por logistica-service
     */
    @SuppressWarnings("null")
    public Contenedor cambiarEstado(Long id, String nuevoEstado) throws ServiceException {
        log.info("Cambiando estado de contenedor {} a {}", id, nuevoEstado);
        
        Contenedor contenedor = repo.findById(id)
                .orElseThrow(() -> new ServiceException("Contenedor no encontrado: " + id));
        
        // Validar estado
        List<String> estadosValidos = Arrays.asList("DISPONIBLE", "EN_DEPOSITO", "CARGADO", "EN_TRANSITO", "ENTREGADO");
        if (!estadosValidos.contains(nuevoEstado)) {
            throw new ServiceException("Estado no válido: " + nuevoEstado + ". Estados válidos: " + estadosValidos);
        }
        
        contenedor.setEstado(nuevoEstado);
        Contenedor actualizado = repo.save(contenedor);
        
        log.info("Contenedor {} actualizado a estado {}", id, nuevoEstado);
        
        return actualizado;
    }

    public Contenedor getByIdentificacionUnica(String identificacionUnica) throws ServiceException {
        return repo.findByIdentificacionUnica(identificacionUnica)
                .orElseThrow(() -> new ServiceException("Contenedor no encontrado con identificación: " + identificacionUnica));
    }

    /**
     * Obtiene el estado completo de un contenedor incluyendo su solicitud activa
     */
    public ContenedorEstadoDTO getEstadoContenedor(String identificacionUnica) throws ServiceException {
        Contenedor contenedor = getByIdentificacionUnica(identificacionUnica);
        
        // Buscar solicitud activa (BORRADOR, PROGRAMADA, EN_TRANSITO)
        List<EstadoSolicitud> estadosActivos = Arrays.asList(
            EstadoSolicitud.BORRADOR, 
            EstadoSolicitud.PROGRAMADA, 
            EstadoSolicitud.EN_TRANSITO
        );
        
        Solicitud solicitudActiva = solicitudRepository
            .findByContenedorAndEstadoIn(contenedor, estadosActivos)
            .orElse(null);
        
        // Construir DTO
        ContenedorEstadoDTO.ContenedorEstadoDTOBuilder builder = ContenedorEstadoDTO.builder()
            .identificacionUnica(contenedor.getIdentificacionUnica())
            .peso(contenedor.getPeso())
            .volumen(contenedor.getVolumen())
            .estadoContenedor(contenedor.getEstado())
            .clienteNombre(contenedor.getCliente().getNombre())
            .clienteApellido(contenedor.getCliente().getApellido())
            .clienteDni(contenedor.getCliente().getDni())
            .tieneSolicitudActiva(solicitudActiva != null);
        
        // Si hay solicitud activa, agregar sus datos
        if (solicitudActiva != null) {
            builder
                .numeroSolicitud(solicitudActiva.getNumeroSolicitud())
                .estadoSolicitud(solicitudActiva.getEstado())
                .origenLatitud(solicitudActiva.getOrigenLatitud())
                .origenLongitud(solicitudActiva.getOrigenLongitud())
                .destinoLatitud(solicitudActiva.getDestinoLatitud())
                .destinoLongitud(solicitudActiva.getDestinoLongitud())
                .costoEstimado(solicitudActiva.getCostoEstimado())
                .tiempoEstimado(solicitudActiva.getTiempoEstimado())
                .rutaId(solicitudActiva.getIdRuta());
        }
        
        return builder.build();
    }

    /**
     * Consulta todos los contenedores pendientes de entrega
     * Incluye contenedores en estados: EN_DEPOSITO, CARGADO, EN_TRANSITO
     * con filtro opcional por estado de contenedor
     * 
     * @param estadoContenedor Filtro opcional: EN_DEPOSITO, CARGADO, EN_TRANSITO
     * @return Lista de contenedores con su información de ubicación actual y estado
     */
    public List<ContenedorPendienteDTO> getContenedoresPendientes(String estadoContenedor) {
        log.info("Consultando contenedores pendientes. Filtro estado: {}", estadoContenedor);
        
        // Buscar solicitudes activas (PROGRAMADA, EN_TRANSITO) con filtro opcional
        List<Solicitud> solicitudesActivas = solicitudRepository.findSolicitudesActivasConFiltro(estadoContenedor);
        
        List<ContenedorPendienteDTO> resultado = new ArrayList<>();
        
        for (Solicitud solicitud : solicitudesActivas) {
            Contenedor contenedor = solicitud.getContenedor();
            Cliente cliente = contenedor.getCliente();
            
            // Validar que la solicitud tenga coordenadas válidas
            if (solicitud.getOrigenLatitud() == null || solicitud.getOrigenLongitud() == null ||
                solicitud.getDestinoLatitud() == null || solicitud.getDestinoLongitud() == null) {
                log.warn("Solicitud {} no tiene coordenadas completas, se omite del listado", solicitud.getNumeroSolicitud());
                continue;
            }
            
            // Determinar ubicación actual según el estado del contenedor y solicitud
            Double latActual;
            Double lonActual;
            String ubicacionDesc;
            String estadoCont = contenedor.getEstado();
            
            // Lógica de ubicación según estado del contenedor
            if ("EN_DEPOSITO".equals(estadoCont) || solicitud.getEstado() == EstadoSolicitud.PROGRAMADA) {
                // Contenedor en depósito o solicitud programada -> está en origen
                latActual = solicitud.getOrigenLatitud();
                lonActual = solicitud.getOrigenLongitud();
                ubicacionDesc = "EN_DEPOSITO".equals(estadoCont) ? "En depósito (origen)" : "Programada (origen)";
            } else if ("CARGADO".equals(estadoCont)) {
                // Contenedor cargado -> aún en origen, listo para partir
                latActual = solicitud.getOrigenLatitud();
                lonActual = solicitud.getOrigenLongitud();
                ubicacionDesc = "Cargado - Listo para partir";
            } else if ("EN_TRANSITO".equals(estadoCont) || solicitud.getEstado() == EstadoSolicitud.EN_TRANSITO) {
                // Contenedor en tránsito -> ubicación intermedia (simulada como punto medio)
                // En un sistema real, esto vendría del GPS del vehículo
                latActual = (solicitud.getOrigenLatitud() + solicitud.getDestinoLatitud()) / 2;
                lonActual = (solicitud.getOrigenLongitud() + solicitud.getDestinoLongitud()) / 2;
                ubicacionDesc = "En tránsito";
            } else {
                // Por defecto, usar origen
                latActual = solicitud.getOrigenLatitud();
                lonActual = solicitud.getOrigenLongitud();
                ubicacionDesc = "Ubicación desconocida";
            }
            
            ContenedorPendienteDTO dto = ContenedorPendienteDTO.builder()
                    .idContenedor(contenedor.getId())
                    .identificacionUnica(contenedor.getIdentificacionUnica())
                    .estadoContenedor(contenedor.getEstado())
                    .peso(contenedor.getPeso())
                    .volumen(contenedor.getVolumen())
                    .idCliente(cliente.getId())
                    .nombreCliente(cliente.getNombre())
                    .emailCliente(cliente.getEmail())
                    .idSolicitud(solicitud.getId())
                    .numeroSolicitud(solicitud.getNumeroSolicitud())
                    .estadoSolicitud(solicitud.getEstado().name())
                    .origenLatitud(solicitud.getOrigenLatitud())
                    .origenLongitud(solicitud.getOrigenLongitud())
                    .destinoLatitud(solicitud.getDestinoLatitud())
                    .destinoLongitud(solicitud.getDestinoLongitud())
                    .latitudActual(latActual)
                    .longitudActual(lonActual)
                    .ubicacionDescripcion(ubicacionDesc)
                    .build();
            
            resultado.add(dto);
        }
        
        log.info("Se encontraron {} contenedores pendientes", resultado.size());
        return resultado;
    }

    @SuppressWarnings("null")
    public void delete(Long id) {
        repo.deleteById(id);
    }
}
