package ar.edu.utn.frc.pedidos.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import ar.edu.utn.frc.pedidos.entities.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByDni(String dni);
    // Optional para manejar la posible ausencia de un Cliente con el DNI dado.
}
