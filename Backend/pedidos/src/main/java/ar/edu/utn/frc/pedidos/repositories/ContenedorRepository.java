package ar.edu.utn.frc.pedidos.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ar.edu.utn.frc.pedidos.entities.Contenedor;
import ar.edu.utn.frc.pedidos.entities.Cliente;
import java.util.List;
import java.util.Optional;

public interface ContenedorRepository extends JpaRepository<Contenedor, Long> {
    boolean existsByIdentificacionUnica(String identificacionUnica);
    boolean existsByClienteAndIdentificacionUnica(Cliente cliente, String identificacionUnica);
    Optional<Contenedor> findByIdentificacionUnica(String identificacionUnica);
    
    /**
     * Busca contenedores pendientes de entrega (no ENTREGADO)
     * con sus solicitudes activas (PROGRAMADA o EN_TRANSITO)
     */
    @Query("SELECT c FROM Contenedor c " +
           "JOIN Solicitud s ON s.contenedor.id = c.id " +
           "WHERE s.estado IN ('PROGRAMADA', 'EN_TRANSITO') " +
           "AND (:estado IS NULL OR c.estado = :estado) " +
           "ORDER BY s.fechaCreacion DESC")
    List<Contenedor> findContenedoresPendientes(@Param("estado") String estado);
}

