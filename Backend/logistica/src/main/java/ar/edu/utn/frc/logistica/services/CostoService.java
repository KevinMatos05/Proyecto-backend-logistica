package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.entities.Tramo;
import ar.edu.utn.frc.logistica.entities.Tarifa;
import ar.edu.utn.frc.logistica.repositories.TarifaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class CostoService {

    @Autowired
    private TarifaRepository tarifaRepository;

    public Double calcularCostoTramo(Double distanciaKm, Double consumoCombustiblePorKm) {
        if (distanciaKm == null || distanciaKm <= 0) {
            throw new IllegalArgumentException("La distancia debe ser mayor a 0");
        }
        
        if (consumoCombustiblePorKm == null || consumoCombustiblePorKm <= 0) {
            throw new IllegalArgumentException("El consumo de combustible debe ser mayor a 0");
        }
        
        // Obtener tarifa vigente
        Tarifa tarifaVigente = obtenerTarifaVigente();
        
        // Costo base por kilómetro
        double costoBase = distanciaKm * tarifaVigente.getCostoKmBase();
        
        // Costo de combustible
        double costoCombustible = distanciaKm * consumoCombustiblePorKm * tarifaVigente.getValorLitroCombustible();
        
        // Cargo por gestión del tramo
        double cargoGestion = tarifaVigente.getCargoGestionPorTramo();
        
        return costoBase + costoCombustible + cargoGestion;
    }

    /**
     * Calcula el costo total de una ruta sumando todos sus tramos
     */
    @SuppressWarnings("null")
    public Double calcularCostoRuta(List<Tramo> tramos) {
        if (tramos == null || tramos.isEmpty()) {
            return 0.0;
        }
        
        return tramos.stream()
            .map(tramo -> tramo.getCostoAproximado() != null ? tramo.getCostoAproximado() : 0.0)
            .reduce(0.0, Double::sum);
    }

    /**
     * Obtiene la tarifa vigente para la fecha actual
     */
    public Tarifa obtenerTarifaVigente() {
        String fechaActual = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        
        List<Tarifa> tarifas = tarifaRepository.findAll();
        
        return tarifas.stream()
            .filter(t -> {
                if (t.getFechaVigenciaDesde() == null) return false;
                
                boolean despuesDeInicio = fechaActual.compareTo(t.getFechaVigenciaDesde()) >= 0;
                
                if (t.getFechaVigenciaHasta() == null) {
                    return despuesDeInicio;
                }
                
                boolean antesDeVencimiento = fechaActual.compareTo(t.getFechaVigenciaHasta()) <= 0;
                
                return despuesDeInicio && antesDeVencimiento;
            })
            .findFirst()
            .orElseThrow(() -> new RuntimeException("No hay tarifa vigente para la fecha actual"));
    }

    /**
     * Calcula el tiempo estimado de un tramo en horas
     * @param distanciaKm Distancia en kilómetros
     * @param velocidadPromedioKmH Velocidad promedio en km/h (por defecto 60 km/h)
     * @return Tiempo estimado en horas
     */
    public Double calcularTiempoEstimado(Double distanciaKm, Double velocidadPromedioKmH) {
        if (distanciaKm == null || distanciaKm <= 0) {
            throw new IllegalArgumentException("La distancia debe ser mayor a 0");
        }
        
        double velocidad = (velocidadPromedioKmH != null && velocidadPromedioKmH > 0) ? velocidadPromedioKmH : 60.0;
        
        return distanciaKm / velocidad;
    }
}
