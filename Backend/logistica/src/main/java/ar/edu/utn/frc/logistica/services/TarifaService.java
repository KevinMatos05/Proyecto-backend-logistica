package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.entities.Tarifa;
import ar.edu.utn.frc.logistica.repositories.TarifaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TarifaService {

    @Autowired
    private TarifaRepository tarifaRepository;

    public List<Tarifa> findAll() {
        return tarifaRepository.findAll();
    }

    @SuppressWarnings("null")
    public Tarifa findById(Long id) {
        Optional<Tarifa> tarifa = tarifaRepository.findById(id);
        return tarifa.orElse(null);
    }

    @SuppressWarnings("null")
    public Tarifa save(Tarifa tarifa) {
        return tarifaRepository.save(tarifa);
    }

    @SuppressWarnings("null")
    public void deleteById(Long id) {
        tarifaRepository.deleteById(id);
    }
}

