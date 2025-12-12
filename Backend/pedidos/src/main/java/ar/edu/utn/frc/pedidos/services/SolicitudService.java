package ar.edu.utn.frc.pedidos.services;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ar.edu.utn.frc.pedidos.dtos.CrearSolicitudDTO;
import ar.edu.utn.frc.pedidos.dtos.SolicitudDetalleDTO;
import ar.edu.utn.frc.pedidos.entities.*;
import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;
import ar.edu.utn.frc.pedidos.repositories.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SolicitudService {

    private final SolicitudRepository repo;
    private final ClienteRepository clienteRepo;
    private final ContenedorRepository contenedorRepo;
    private final KeycloakService keycloakService;

    public List<Solicitud> getAll() {
        return repo.findAll();
    }

    @SuppressWarnings("null")
    public Solicitud getById(Long id) throws ServiceException {
        return repo.findById(id)
                .orElseThrow(() -> new ServiceException("Solicitud no encontrada"));
    }

    /**
     * Flujo correcto de creación de solicitud:
     * 1. Verificar/crear cliente (y registrarlo en Keycloak si es nuevo)
     * 2. Crear contenedor del cliente con identificación única
     * 3. Crear solicitud con estado inicial (BORRADOR)
     * 4. Las coordenadas y costos se agregarán cuando pase a PROGRAMADA
     */
    @SuppressWarnings("null")
    @Transactional
    public Solicitud crearSolicitud(CrearSolicitudDTO dto) throws ServiceException {
        
        // 1. VERIFICAR/CREAR CLIENTE (y registrar en Keycloak si es nuevo)
        log.info("Paso 1: Verificando/creando cliente con DNI: {}", dto.getDniCliente());
        
        Optional<Cliente> clienteExistente = clienteRepo.findByDni(dto.getDniCliente());
        Cliente cliente;
        
        if (clienteExistente.isPresent()) {
            // Cliente ya existe
            cliente = clienteExistente.get();
            log.info("Cliente existente encontrado: {}", cliente.getId());
        } else {
            // Crear nuevo cliente
            // Separar nombre y apellido si vienen en un solo campo
            String nombre = dto.getNombreCliente();
            String apellido = dto.getApellidoCliente();
            
            // Si no viene apellido pero el nombre tiene espacios, separar
            if ((apellido == null || apellido.trim().isEmpty()) && nombre != null && nombre.contains(" ")) {
                String[] partes = nombre.trim().split("\\s+", 2);
                nombre = partes[0];
                apellido = partes.length > 1 ? partes[1] : "";
            }
            
            // Si aún no hay apellido, usar el mismo nombre
            if (apellido == null || apellido.trim().isEmpty()) {
                apellido = nombre;
            }
            
            cliente = Cliente.builder()
                    .nombre(nombre)
                    .apellido(apellido)
                    .dni(dto.getDniCliente())
                    .telefono(dto.getTelefonoCliente())
                    .email(dto.getEmailCliente())
                    .direccion(dto.getDireccionCliente())
                    .build();
            
            // Guardar en PostgreSQL
            cliente = clienteRepo.save(cliente);
            log.info("Nuevo cliente creado en PostgreSQL con ID: {} (nombre: {}, apellido: {})", 
                cliente.getId(), nombre, apellido);
            
            try {
                // Validar que vengan los datos necesarios para Keycloak
                if (dto.getPasswordCliente() == null || dto.getPasswordCliente().trim().isEmpty()) {
                    throw new ServiceException("La contraseña es requerida para crear un nuevo cliente");
                }
                
                if (dto.getEmailCliente() == null || dto.getEmailCliente().trim().isEmpty()) {
                    throw new ServiceException("El email es requerido para crear un nuevo cliente");
                }
                
                // Registrar en Keycloak
                String keycloakId = keycloakService.registrarUsuario(
                    nombre,
                    apellido,
                    dto.getEmailCliente(),
                    dto.getDniCliente(),
                    dto.getPasswordCliente()
                );
                
                // Actualizar cliente con keycloakId
                cliente.setKeycloakId(keycloakId);
                cliente = clienteRepo.save(cliente);
                log.info("Cliente registrado en Keycloak con ID: {}", keycloakId);
                
            } catch (ServiceException e) {
                // Re-lanzar ServiceException tal cual
                throw e;
            } catch (Exception e) {
                // Si falla Keycloak, rollback (la transacción se encarga)
                log.error("Error al registrar cliente en Keycloak: {}", e.getMessage(), e);
                throw new ServiceException("Error al registrar cliente en Keycloak: " + e.getMessage());
            }
        }

        // 2. CREAR CONTENEDOR del cliente con identificación única
        log.info("Paso 2: Creando contenedor del cliente con identificación única: {}", dto.getIdentificacionUnica());
        
        // Validar que el cliente no tenga ya un contenedor con esa identificación
        if (contenedorRepo.existsByClienteAndIdentificacionUnica(cliente, dto.getIdentificacionUnica())) {
            throw new ServiceException("El cliente ya tiene un contenedor con la identificación: " + dto.getIdentificacionUnica());
        }

        Contenedor contenedor = Contenedor.builder()
                .identificacionUnica(dto.getIdentificacionUnica())
                .peso(dto.getPeso())
                .volumen(dto.getVolumen())
                .estado("DISPONIBLE")
                .cliente(cliente)  // Asociar contenedor al cliente
                .build();
        contenedor = contenedorRepo.save(contenedor);
        log.info("Contenedor creado con ID: {} para el cliente: {}", contenedor.getId(), cliente.getNombre());

        // 3. CREAR SOLICITUD con estado inicial (BORRADOR)
        // En estado BORRADOR no se requieren coordenadas ni costos/tiempos
        log.info("Paso 3: Creando solicitud en estado BORRADOR");
        
        Solicitud solicitud = Solicitud.builder()
                .numeroSolicitud(generarNumeroSolicitud())
                .cliente(cliente)
                .contenedor(contenedor)
                .estado(EstadoSolicitud.BORRADOR) // Estado inicial
                // Las coordenadas, costos y tiempos se agregarán cuando se programe la solicitud
                .build();

        solicitud = repo.save(solicitud);
        log.info("Solicitud creada exitosamente con número: {} y estado: {}", 
                 solicitud.getNumeroSolicitud(), solicitud.getEstado());

        return solicitud;
    }

    // Cambiar estado de solicitud
    @SuppressWarnings("null")
    public Solicitud cambiarEstado(Long id, EstadoSolicitud nuevoEstado) throws ServiceException {
        Solicitud solicitud = getById(id);
        solicitud.setEstado(nuevoEstado);
        return repo.save(solicitud);
    }

    // Consultar por estado
    public List<Solicitud> getByEstado(EstadoSolicitud estado) {
        return repo.findByEstado(estado);
    }

    // Consultar contenedores pendientes de entrega
    public List<Solicitud> getContenedoresPendientes() {
        return repo.findByEstadoIn(
                List.of(EstadoSolicitud.PROGRAMADA, EstadoSolicitud.EN_TRANSITO)
        );
    }
    // Buscar por número de solicitud (para seguimiento de clientes)
    public Solicitud getByNumeroSolicitud(String numeroSolicitud) throws ServiceException {
        return repo.findByNumeroSolicitud(numeroSolicitud)
                .orElseThrow(() -> new ServiceException("Solicitud no encontrada con número: " + numeroSolicitud));
    }

    @SuppressWarnings("null")
    public void delete(Long id) {
        repo.deleteById(id);
    }

    private String generarNumeroSolicitud() {
        return "SOL-" + System.currentTimeMillis();
    }

    // Método para convertir Solicitud a SolicitudDetalleDTO
    public SolicitudDetalleDTO toDetalleDTO(Solicitud solicitud) {
        return SolicitudDetalleDTO.builder()
                .id(solicitud.getId())
                .numeroSeguimiento(solicitud.getNumeroSolicitud())
                .estado(solicitud.getEstado())
                .fechaCreacion(solicitud.getFechaCreacion())
                // Datos del cliente
                .nombreCliente(solicitud.getCliente().getNombre())
                .apellidoCliente(solicitud.getCliente().getApellido())
                .dniCliente(solicitud.getCliente().getDni())
                .telefonoCliente(solicitud.getCliente().getTelefono())
                .emailCliente(solicitud.getCliente().getEmail())
                .direccionCliente(solicitud.getCliente().getDireccion())
                // Datos del contenedor
                .identificacionUnica(solicitud.getContenedor().getIdentificacionUnica())
                .peso(solicitud.getContenedor().getPeso())
                .volumen(solicitud.getContenedor().getVolumen())
                // Ubicaciones
                .origenLatitud(solicitud.getOrigenLatitud())
                .origenLongitud(solicitud.getOrigenLongitud())
                .destinoLatitud(solicitud.getDestinoLatitud())
                .destinoLongitud(solicitud.getDestinoLongitud())
                // Costos y tiempos
                .costoEstimado(solicitud.getCostoEstimado())
                .tiempoEstimado(solicitud.getTiempoEstimado())
                .costoFinal(solicitud.getCostoFinal())
                .tiempoReal(solicitud.getTiempoReal())
                // Ruta
                .rutaId(solicitud.getIdRuta())
                .build();
    }

    // Método para convertir lista de Solicitudes a DTOs
    public List<SolicitudDetalleDTO> toDetalleDTOList(List<Solicitud> solicitudes) {
        return solicitudes.stream()
                .map(this::toDetalleDTO)
                .collect(Collectors.toList());
    }
}