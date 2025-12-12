package ar.edu.utn.frc.pedidos.services;

import ar.edu.utn.frc.pedidos.entities.Contenedor;
import ar.edu.utn.frc.pedidos.entities.Solicitud;
import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;
import org.springframework.stereotype.Service;

@Service
public class ValidacionService {

    /**
     * Valida que un contenedor cumpla con las reglas de negocio
     */
    public void validarContenedor(Contenedor contenedor) throws ServiceException {
        if (contenedor.getPeso() == null || contenedor.getPeso() <= 0) {
            throw new ServiceException("El peso del contenedor debe ser mayor a 0");
        }
        
        if (contenedor.getVolumen() == null || contenedor.getVolumen() <= 0) {
            throw new ServiceException("El volumen del contenedor debe ser mayor a 0");
        }
        
        // Validación de peso máximo según tipo
        if (contenedor.getPeso() > 30000) { // 30 toneladas
            throw new ServiceException("El peso del contenedor no puede exceder 30 toneladas");
        }
        
        // Validación de volumen máximo
        if (contenedor.getVolumen() > 100) { // 100 m³
            throw new ServiceException("El volumen del contenedor no puede exceder 100 m³");
        }
        
        // Validación de identificación única
        if (contenedor.getIdentificacionUnica() == null || contenedor.getIdentificacionUnica().trim().isEmpty()) {
            throw new ServiceException("El contenedor debe tener una identificación única");
        }
    }

    /**
     * Valida que una solicitud pueda cambiar de estado
     * Estados permitidos: BORRADOR -> PROGRAMADA -> EN_TRANSITO -> ENTREGADA
     */
    public void validarCambioEstado(EstadoSolicitud estadoActual, EstadoSolicitud nuevoEstado) throws ServiceException {
        if (estadoActual == null || nuevoEstado == null) {
            throw new ServiceException("Los estados no pueden ser nulos");
        }
        
        // Validar transiciones permitidas según el enunciado
        switch (estadoActual) {
            case BORRADOR:
                if (nuevoEstado != EstadoSolicitud.PROGRAMADA) {
                    throw new ServiceException("Una solicitud BORRADOR solo puede pasar a PROGRAMADA");
                }
                break;
            case PROGRAMADA:
                if (nuevoEstado != EstadoSolicitud.EN_TRANSITO) {
                    throw new ServiceException("Una solicitud PROGRAMADA solo puede pasar a EN_TRANSITO");
                }
                break;
            case EN_TRANSITO:
                if (nuevoEstado != EstadoSolicitud.ENTREGADA) {
                    throw new ServiceException("Una solicitud EN_TRANSITO solo puede pasar a ENTREGADA");
                }
                break;
            case ENTREGADA:
                throw new ServiceException("No se puede cambiar el estado de una solicitud ENTREGADA");
            default:
                throw new ServiceException("Estado no reconocido: " + estadoActual);
        }
    }

    /**
     * Valida que una solicitud cumpla con las reglas de negocio
     */
    public void validarSolicitud(Solicitud solicitud) throws ServiceException {
        if (solicitud.getCliente() == null) {
            throw new ServiceException("La solicitud debe tener un cliente asociado");
        }
        
        if (solicitud.getContenedor() == null) {
            throw new ServiceException("La solicitud debe tener un contenedor asociado");
        }
        
        // Validar costos si están presentes
        if (solicitud.getCostoEstimado() != null && solicitud.getCostoEstimado() < 0) {
            throw new ServiceException("El costo estimado no puede ser negativo");
        }
        
        if (solicitud.getCostoFinal() != null && solicitud.getCostoFinal() < 0) {
            throw new ServiceException("El costo final no puede ser negativo");
        }
        
        // Validar tiempos si están presentes
        if (solicitud.getTiempoEstimado() != null && solicitud.getTiempoEstimado() < 0) {
            throw new ServiceException("El tiempo estimado no puede ser negativo");
        }
        
        if (solicitud.getTiempoReal() != null && solicitud.getTiempoReal() < 0) {
            throw new ServiceException("El tiempo real no puede ser negativo");
        }
    }
}
