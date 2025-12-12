package ar.edu.utn.frc.pedidos.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ar.edu.utn.frc.pedidos.entities.Contenedor;
import ar.edu.utn.frc.pedidos.entities.Solicitud;
import ar.edu.utn.frc.pedidos.enums.EstadoSolicitud;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {
    List<Solicitud> findByEstado(EstadoSolicitud estado);
    List<Solicitud> findByEstadoIn(List<EstadoSolicitud> estados);
    Optional<Solicitud> findByNumeroSolicitud(String numeroSolicitud);
    Optional<Solicitud> findByContenedorAndEstadoIn(Contenedor contenedor, List<EstadoSolicitud> estados);
    
    /**
     * Busca solicitudes activas (PROGRAMADA, EN_TRANSITO) con filtro opcional de estado de contenedor
     */
    @Query("SELECT s FROM Solicitud s " +
           "WHERE s.estado IN ('PROGRAMADA', 'EN_TRANSITO') " +
           "AND (:estadoContenedor IS NULL OR s.contenedor.estado = :estadoContenedor) " +
           "ORDER BY s.fechaCreacion DESC")
    List<Solicitud> findSolicitudesActivasConFiltro(@Param("estadoContenedor") String estadoContenedor);
}
