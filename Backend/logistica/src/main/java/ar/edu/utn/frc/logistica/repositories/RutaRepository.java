package ar.edu.utn.frc.logistica.repositories;

import ar.edu.utn.frc.logistica.entities.Ruta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RutaRepository extends JpaRepository<Ruta, Long> {
    
    /**
     * Busca una ruta por su solicitudId
     * @param solicitudId ID de la solicitud
     * @return Optional con la ruta si existe
     */
    @Query("SELECT r FROM Ruta r WHERE r.solicitudId = :solicitudId")
    Optional<Ruta> findBySolicitudId(@Param("solicitudId") Long solicitudId);
    
    /**
     * Verifica si existe una ruta para una solicitud específica
     * @param solicitudId ID de la solicitud
     * @return true si existe, false en caso contrario
     */
    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END FROM Ruta r WHERE r.solicitudId = :solicitudId")
    boolean existsBySolicitudId(@Param("solicitudId") Long solicitudId);
}
