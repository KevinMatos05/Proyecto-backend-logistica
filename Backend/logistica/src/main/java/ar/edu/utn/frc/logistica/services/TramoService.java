package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.dtos.CrearTramoDTO;
import ar.edu.utn.frc.logistica.entities.Ruta;
import ar.edu.utn.frc.logistica.entities.Tramo;
import ar.edu.utn.frc.logistica.entities.Camion;
import ar.edu.utn.frc.logistica.entities.Deposito;
import ar.edu.utn.frc.logistica.enums.EstadoTramo;
import ar.edu.utn.frc.logistica.repositories.CamionRepository;
import ar.edu.utn.frc.logistica.repositories.DepositoRepository;
import ar.edu.utn.frc.logistica.repositories.RutaRepository;
import ar.edu.utn.frc.logistica.repositories.TramoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TramoService {

    private final TramoRepository tramoRepository;
    private final RutaRepository rutaRepository;
    private final CamionRepository camionRepository;
    private final DepositoRepository depositoRepository;

    public List<Tramo> findAll() {
        return tramoRepository.findAll();
    }

    @SuppressWarnings("null")
    public Tramo findById(Long id) {
        Optional<Tramo> tramo = tramoRepository.findById(id);
        return tramo.orElse(null);
    }

    @SuppressWarnings("null")
    public Tramo save(Tramo tramo) {
        return tramoRepository.save(tramo);
    }

    @SuppressWarnings("null")
    public void deleteById(Long id) {
        tramoRepository.deleteById(id);
    }

    @SuppressWarnings("null")
    @Transactional
    public Tramo crearDesdeDTO(CrearTramoDTO dto) {
        Tramo tramo = Tramo.builder()
                .origenLat(dto.getOrigenLat())
                .origenLong(dto.getOrigenLong())
                .destinoLat(dto.getDestinoLat())
                .destinoLong(dto.getDestinoLong())
                .tipo(dto.getTipo())
                .estado(dto.getEstado() != null ? dto.getEstado() : EstadoTramo.ESTIMADO.name())
                .costoAproximado(dto.getCostoAproximado())
                .build();

        // Asignar ruta
        if (dto.getRutaId() != null) {
            Ruta ruta = rutaRepository.findById(dto.getRutaId())
                    .orElseThrow(() -> new RuntimeException("Ruta no encontrada: " + dto.getRutaId()));
            tramo.setRuta(ruta);
        }

        // Asignar camión si existe
        if (dto.getCamionId() != null) {
            Camion camion = camionRepository.findById(dto.getCamionId())
                    .orElseThrow(() -> new RuntimeException("Camión no encontrado: " + dto.getCamionId()));
            tramo.setCamion(camion);
        }

        // Asignar depósitos si existen
        if (dto.getDepositoOrigenId() != null) {
            Deposito deposito = depositoRepository.findById(dto.getDepositoOrigenId())
                    .orElseThrow(() -> new RuntimeException("Depósito origen no encontrado: " + dto.getDepositoOrigenId()));
            tramo.setDepositoOrigen(deposito);
        }

        if (dto.getDepositoDestinoId() != null) {
            Deposito deposito = depositoRepository.findById(dto.getDepositoDestinoId())
                    .orElseThrow(() -> new RuntimeException("Depósito destino no encontrado: " + dto.getDepositoDestinoId()));
            tramo.setDepositoDestino(deposito);
        }

        return tramoRepository.save(tramo);
    }
}

