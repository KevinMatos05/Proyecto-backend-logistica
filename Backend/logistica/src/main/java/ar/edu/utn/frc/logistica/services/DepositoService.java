package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.entities.Deposito;
import ar.edu.utn.frc.logistica.repositories.DepositoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class DepositoService {

    @Autowired
    private DepositoRepository depositoRepository;

    public List<Deposito> findAll() {
        return depositoRepository.findAll();
    }

    @SuppressWarnings("null")
    public Deposito findById(Long id) {
        Optional<Deposito> deposito = depositoRepository.findById(id);
        return deposito.orElse(null);
    }

    @SuppressWarnings("null")
    public Deposito save(Deposito deposito) {
        return depositoRepository.save(deposito);
    }

    @SuppressWarnings("null")
    public void deleteById(Long id) {
        depositoRepository.deleteById(id);
    }
}

