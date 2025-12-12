package ar.edu.utn.frc.logistica.repositories;

import ar.edu.utn.frc.logistica.entities.Camion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CamionRepository extends JpaRepository<Camion, Long> {
}
