package ar.edu.utn.frc.pedidos.services;

import java.util.List;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ar.edu.utn.frc.pedidos.entities.Cliente;
import ar.edu.utn.frc.pedidos.repositories.ClienteRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClienteService {

    private final ClienteRepository repository;
    private final KeycloakService keycloakService;

    public List<Cliente> getAll() {
        return repository.findAll();
    }
    
    @SuppressWarnings("null")
    public Cliente getById(Long id) throws ServiceException {
        return repository.findById(id)
                .orElseThrow(() -> new ServiceException("Cliente no encontrado"));
    }

    /**
     * Crea un cliente en PostgreSQL y lo registra en Keycloak
     */
    @SuppressWarnings("null")
    public Cliente create(Cliente cliente, String password) throws ServiceException {
        // Verificar si ya existe un cliente con ese DNI
        if (repository.findByDni(cliente.getDni()).isPresent()) {
            throw new ServiceException("Ya existe un cliente con ese DNI");
        }
        // Verificar que haya un @ en el mail
        if (!cliente.getEmail().contains("@")) {
            throw new ServiceException("El email proporcionado no es válido");
        }
        // Verificar que nombre y apellido no estén vacíos
        if (cliente.getNombre() == null || cliente.getNombre().isBlank() ||
            cliente.getApellido() == null || cliente.getApellido().isBlank()) {
            throw new ServiceException("El nombre y apellido no pueden estar vacíos");
        }
        // Verificar que DNI no esté vacío
        if (cliente.getDni() == null || cliente.getDni().isBlank()) {
            throw new ServiceException("El DNI no puede estar vacío");
        }

        // Guardar en PostgreSQL primero
        Cliente clienteGuardado = repository.save(cliente);
        
        try {
            // Registrar en Keycloak
            String keycloakId = keycloakService.registrarUsuario(
                cliente.getNombre(),
                cliente.getApellido(),
                cliente.getEmail(),
                cliente.getDni(),
                password
            );
            
            // Actualizar el cliente con el keycloakId
            clienteGuardado.setKeycloakId(keycloakId);
            clienteGuardado = repository.save(clienteGuardado);
            
            log.info("Cliente creado exitosamente en PostgreSQL y Keycloak: {}", cliente.getDni());
            
        } catch (Exception e) {
            // Si falla Keycloak, eliminamos el cliente de PostgreSQL para mantener consistencia
            repository.delete(clienteGuardado);
            log.error("Error al crear usuario en Keycloak, cliente eliminado de PostgreSQL: {}", e.getMessage());
            throw new ServiceException("Error al registrar cliente: " + e.getMessage());
        }
        
        return clienteGuardado;
    }

    @SuppressWarnings("null")
    public void delete(Long id) throws ServiceException {
        Cliente cliente = getById(id);
        
        // Eliminar de Keycloak si tiene keycloakId
        if (cliente.getKeycloakId() != null && !cliente.getKeycloakId().isEmpty()) {
            try {
                keycloakService.eliminarUsuario(cliente.getKeycloakId());
                log.info("Usuario eliminado de Keycloak: {}", cliente.getKeycloakId());
            } catch (Exception e) {
                log.warn("No se pudo eliminar el usuario de Keycloak: {}", e.getMessage());
            }
        }
        
        // Eliminar de PostgreSQL
        repository.deleteById(id);
        log.info("Cliente eliminado de PostgreSQL: {}", id);
    }

    // Busqueda por DNI
    @SuppressWarnings("null")
    public Cliente getByDni(String dni) throws ServiceException {
        return repository.findByDni(dni)
                .orElseThrow(() -> new ServiceException("Cliente no encontrado con DNI: " + dni));
    }
}
