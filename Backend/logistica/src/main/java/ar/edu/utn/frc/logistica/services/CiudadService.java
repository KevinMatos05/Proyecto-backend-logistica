package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.entities.Ciudad;
import ar.edu.utn.frc.logistica.repositories.CiudadRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CiudadService {

    private final CiudadRepository ciudadRepository;

    public List<Ciudad> findAll() {
        return ciudadRepository.findAll();
    }

    @SuppressWarnings("null")
    public Ciudad findById(Long id) {
        return ciudadRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Ciudad no encontrada con ID: " + id));
    }
    
    public Ciudad findByNombre(String nombre) {
        return ciudadRepository.findByNombreIgnoreCase(nombre)
            .orElseThrow(() -> new RuntimeException("Ciudad no encontrada: " + nombre));
    }

    @SuppressWarnings("null")
    @Transactional
    public Ciudad save(Ciudad ciudad) {
        if (ciudad.getId() == null && ciudadRepository.existsByNombreIgnoreCase(ciudad.getNombre())) {
            throw new RuntimeException("Ya existe una ciudad con el nombre: " + ciudad.getNombre());
        }
        return ciudadRepository.save(ciudad);
    }

    @SuppressWarnings("null")
    @Transactional
    public Ciudad update(Long id, Ciudad ciudad) {
        Ciudad existente = findById(id);
        
        // Validar nombre único si cambió
        if (!existente.getNombre().equalsIgnoreCase(ciudad.getNombre()) && 
            ciudadRepository.existsByNombreIgnoreCase(ciudad.getNombre())) {
            throw new RuntimeException("Ya existe una ciudad con el nombre: " + ciudad.getNombre());
        }
        
        existente.setNombre(ciudad.getNombre());
        existente.setProvincia(ciudad.getProvincia());
        existente.setLatitud(ciudad.getLatitud());
        existente.setLongitud(ciudad.getLongitud());
        existente.setDescripcion(ciudad.getDescripcion());
        
        return ciudadRepository.save(existente);
    }

    @SuppressWarnings("null")
    @Transactional
    public void deleteById(Long id) {
        if (!ciudadRepository.existsById(id)) {
            throw new RuntimeException("Ciudad no encontrada con ID: " + id);
        }
        ciudadRepository.deleteById(id);
    }
}
