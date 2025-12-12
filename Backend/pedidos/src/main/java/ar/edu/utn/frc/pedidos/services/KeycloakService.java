package ar.edu.utn.frc.pedidos.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.ws.rs.core.Response;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class KeycloakService {

    private final Keycloak keycloak;

    @Value("${keycloak.target.realm}")
    private String targetRealm;

    /**
     * Registra un nuevo usuario en Keycloak
     * 
     * @param nombre
     * @param apellido
     * @param email
     * @param dni - se usa como username
     * @param password
     * @return el ID del usuario creado en Keycloak
     * @throws ServiceException si hay error en la creación
     */
    public String registrarUsuario(String nombre, String apellido, String email, String dni, String password) 
            throws ServiceException {
        try {
            RealmResource realmResource = keycloak.realm(targetRealm);
            UsersResource usersResource = realmResource.users();

            // Verificar si el usuario ya existe por DNI
            List<UserRepresentation> existingUsers = usersResource.search(dni);
            if (!existingUsers.isEmpty()) {
                log.warn("El usuario con DNI {} ya existe en Keycloak", dni);
                throw new ServiceException("Ya existe un usuario registrado con ese DNI");
            }

            // Verificar si el email ya existe
            List<UserRepresentation> existingEmail = usersResource.searchByEmail(email, true);
            if (!existingEmail.isEmpty()) {
                log.warn("El email {} ya existe en Keycloak", email);
                throw new ServiceException("Ya existe un usuario registrado con ese email");
            }
            // Verificar que nombre y apellido no estén vacíos
            if (nombre == null || nombre.isBlank() ||
                apellido == null || apellido.isBlank()) {
                throw new ServiceException("El nombre y apellido no pueden estar vacíos");
            }
            // Verificar que DNI no esté vacío
            if (dni == null || dni.isBlank()) {
                throw new ServiceException("El DNI no puede estar vacío");
            }

            // Crear representación del usuario
            UserRepresentation user = new UserRepresentation();
            user.setEnabled(true);
            user.setUsername(dni);
            user.setEmail(email);
            user.setFirstName(nombre);
            user.setLastName(apellido);
            user.setEmailVerified(true);

            // Crear usuario
            Response response = usersResource.create(user);
            
            if (response.getStatus() != 201) {
                String responseBody = response.hasEntity() ? response.readEntity(String.class) : "Sin detalles";
                String errorMsg = String.format(
                    "Error al crear usuario en Keycloak. Status: %d, Detalles: %s", 
                    response.getStatus(), responseBody
                );
                log.error(errorMsg);
                response.close();
                throw new ServiceException(errorMsg);
            }

            // Obtener el ID del usuario creado
            String userId = response.getLocation().getPath().replaceAll(".*/([^/]+)$", "$1");
            log.info("Usuario creado en Keycloak con ID: {}", userId);

            // Establecer contraseña
            CredentialRepresentation credential = new CredentialRepresentation();
            credential.setType(CredentialRepresentation.PASSWORD);
            credential.setValue(password);
            credential.setTemporary(false);

            usersResource.get(userId).resetPassword(credential);
            log.info("Contraseña establecida para usuario: {}", dni);

            // Asignar rol de cliente (si existe el rol)
            try {
                assignClientRole(userId);
            } catch (Exception e) {
                log.warn("No se pudo asignar el rol 'cliente' al usuario: {}", e.getMessage());
            }

            response.close();
            return userId;

        } catch (Exception e) {
            log.error("Error registrando usuario en Keycloak: {}", e.getMessage(), e);
            throw new ServiceException("Error al registrar usuario en Keycloak: " + e.getMessage());
        }
    }

    /**
     * Asigna el rol 'CLIENTE' al usuario
     */
    private void assignClientRole(String userId) {
        try {
            RealmResource realmResource = keycloak.realm(targetRealm);
            var roleRepresentation = realmResource.roles().get("CLIENTE").toRepresentation();
            realmResource.users().get(userId).roles().realmLevel()
                    .add(Collections.singletonList(roleRepresentation));
            log.info("Rol 'CLIENTE' asignado al usuario con ID: {}", userId);
        } catch (Exception e) {
            log.warn("El rol 'CLIENTE' no existe en el realm o hubo un error: {}", e.getMessage());
        }
    }

    /**
     * Elimina un usuario de Keycloak
     */
    public void eliminarUsuario(String keycloakId) {
        try {
            RealmResource realmResource = keycloak.realm(targetRealm);
            UsersResource usersResource = realmResource.users();
            usersResource.get(keycloakId).remove();
            log.info("Usuario eliminado de Keycloak: {}", keycloakId);
        } catch (Exception e) {
            log.error("Error eliminando usuario de Keycloak: {}", e.getMessage(), e);
        }
    }

    /**
     * Busca un usuario por DNI (username)
     */
    public String buscarUsuarioPorDni(String dni) {
        try {
            RealmResource realmResource = keycloak.realm(targetRealm);
            UsersResource usersResource = realmResource.users();
            List<UserRepresentation> users = usersResource.search(dni);
            
            if (!users.isEmpty()) {
                return users.get(0).getId();
            }
            return null;
        } catch (Exception e) {
            log.error("Error buscando usuario en Keycloak: {}", e.getMessage(), e);
            return null;
        }
    }
}
