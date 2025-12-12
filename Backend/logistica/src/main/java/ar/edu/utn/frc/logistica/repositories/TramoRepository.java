package ar.edu.utn.frc.logistica.repositories;

import ar.edu.utn.frc.logistica.entities.Tramo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TramoRepository extends JpaRepository<Tramo, Long> {
}
