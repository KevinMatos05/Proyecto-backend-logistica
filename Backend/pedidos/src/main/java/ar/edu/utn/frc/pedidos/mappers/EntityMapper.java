package ar.edu.utn.frc.pedidos.mappers;

import ar.edu.utn.frc.pedidos.dtos.*;
import ar.edu.utn.frc.pedidos.entities.Cliente;
import ar.edu.utn.frc.pedidos.entities.Contenedor;
import ar.edu.utn.frc.pedidos.entities.Solicitud;

public class EntityMapper {
    
    // ==================== Entity to DTO ====================
    
    public static ClienteResponseDTO toClienteDTO(Cliente cliente) {
        if (cliente == null) return null;
        
        return ClienteResponseDTO.builder()
                .id(cliente.getId())
                .nombre(cliente.getNombre())
                .apellido(cliente.getApellido())
                .dni(cliente.getDni())
                .telefono(cliente.getTelefono())
                .email(cliente.getEmail())
                .direccion(cliente.getDireccion())
                .build();
    }
    
    public static ContenedorResponseDTO toContenedorDTO(Contenedor contenedor) {
        if (contenedor == null) return null;
        
        return ContenedorResponseDTO.builder()
                .id(contenedor.getId())
                .identificacionUnica(contenedor.getIdentificacionUnica())
                .peso(contenedor.getPeso())
                .volumen(contenedor.getVolumen())
                .estado(contenedor.getEstado())
                .build();
    }
    
    public static SolicitudResponseDTO toSolicitudDTO(Solicitud solicitud) {
        if (solicitud == null) return null;
        
        return SolicitudResponseDTO.builder()
                .id(solicitud.getId())
                .numeroSolicitud(solicitud.getNumeroSolicitud())
                .cliente(toClienteDTO(solicitud.getCliente()))
                .contenedor(toContenedorDTO(solicitud.getContenedor()))
                .ciudadOrigen(solicitud.getCiudadOrigen())
                .ciudadDestino(solicitud.getCiudadDestino())
                .origenLatitud(solicitud.getOrigenLatitud())
                .origenLongitud(solicitud.getOrigenLongitud())
                .destinoLatitud(solicitud.getDestinoLatitud())
                .destinoLongitud(solicitud.getDestinoLongitud())
                .costoEstimado(solicitud.getCostoEstimado())
                .tiempoEstimado(solicitud.getTiempoEstimado())
                .costoFinal(solicitud.getCostoFinal())
                .tiempoReal(solicitud.getTiempoReal())
                .estado(solicitud.getEstado())
                .idRuta(solicitud.getIdRuta())
                .build();
    }

    // ==================== DTO to Entity ====================
    
    public static Cliente toCliente(CrearClienteDTO dto) {
        if (dto == null) return null;
        
        return Cliente.builder()
                .nombre(dto.getNombre())
                .apellido(dto.getApellido())
                .dni(dto.getDni())
                .telefono(dto.getTelefono())
                .email(dto.getEmail())
                .direccion(dto.getDireccion())
                .build();
    }
    
    public static Contenedor toContenedor(CrearContenedorDTO dto) {
        if (dto == null) return null;
        
        return Contenedor.builder()
                .peso(dto.getPeso())
                .volumen(dto.getVolumen())
                .estado("REGISTRADO")
                .build();
    }
    
    /**
     * Convierte CrearSolicitudDTO a entidad Solicitud (sin cliente ni contenedor)
     * El servicio debe asignar cliente y contenedor por separado
     * En estado BORRADOR no tiene coordenadas ni costos/tiempos
     */
    public static Solicitud toSolicitud(CrearSolicitudDTO dto) {
        if (dto == null) return null;
        
        // En estado BORRADOR solo se crea la estructura básica
        // Las coordenadas y costos se agregarán cuando se programe
        return Solicitud.builder().build();
    }
}

