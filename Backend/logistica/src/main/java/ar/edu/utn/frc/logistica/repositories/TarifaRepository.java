package ar.edu.utn.frc.logistica.repositories;

import ar.edu.utn.frc.logistica.entities.Tarifa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TarifaRepository extends JpaRepository<Tarifa, Long> {
}
