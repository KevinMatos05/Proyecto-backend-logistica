package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.entities.Camion;
import ar.edu.utn.frc.logistica.entities.Tarifa;
import ar.edu.utn.frc.logistica.entities.Tramo;
import ar.edu.utn.frc.logistica.repositories.TarifaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CalculoCostoService {

    private final TarifaRepository tarifaRepository;

    /**
     * Calcula el costo aproximado de un tramo basado en tarifas vigentes
     * Fórmula: cargo gestión + (distancia × costo_km_base) + (distancia × consumo_promedio × valor_litro)
     */
    public Double calcularCostoAproximado(Double distanciaKm, Double pesoContenedor, Double volumenContenedor) {
        log.info("Calculando costo aproximado para distancia: {} km", distanciaKm);
        
        Tarifa tarifaVigente = obtenerTarifaVigente();
        if (tarifaVigente == null) {
            throw new RuntimeException("No hay tarifa vigente configurada");
        }

        // Cargo base de gestión por tramo
        // Se obtiene de la tarifa vigente
        Double cargoGestion = tarifaVigente.getCargoGestionPorTramo();
        
        // Costo por kilómetro recorrido
        // Distancia × costo_km_base
        Double costoKilometraje = distanciaKm * tarifaVigente.getCostoKmBase();
        
        // Consumo de combustible estimado (consumo promedio general × distancia × precio litro)
        // Usamos 0.35 L/km como consumo promedio estimado
        Double consumoPromedioGeneral = 0.35;
        Double costoCombustible = distanciaKm * consumoPromedioGeneral * tarifaVigente.getValorLitroCombustible();
        
        Double costoTotal = cargoGestion + costoKilometraje + costoCombustible;
        
        log.info("Costo aproximado calculado: ${} (Gestión: ${}, Km: ${}, Combustible: ${})", 
                costoTotal, cargoGestion, costoKilometraje, costoCombustible);
        
        return costoTotal;
    }

    /**
     * Calcula el costo real de un tramo con el camión específico asignado
     * Fórmula: cargo gestión + (distancia × costo_km_camion) + (distancia × consumo_camion × valor_litro) + costo_estadia_deposito
     */
    public Double calcularCostoReal(Tramo tramo, Double distanciaKm, Camion camion) {
        log.info("Calculando costo real para tramo {} con camión {}", tramo.getId(), camion.getDominio());
        
        Tarifa tarifaVigente = obtenerTarifaVigente();
        if (tarifaVigente == null) {
            throw new RuntimeException("No hay tarifa vigente configurada");
        }

        // Cargo base de gestión
        Double cargoGestion = tarifaVigente.getCargoGestionPorTramo();
        
        // Costo específico del camión por kilómetro
        Double costoKilometraje = distanciaKm * camion.getCostoKm();
        
        // Combustible real del camión
        // IMPORTANTE: consumoCombustible está en litros/100km, por eso dividimos por 100
        Double consumoPorKm = camion.getConsumoCombustible() / 100.0;
        Double costoCombustible = distanciaKm * consumoPorKm * tarifaVigente.getValorLitroCombustible();
        
        // Costo de estadía en depósito (si aplica)
        // Se calcula usando las fechas reales del tramo y el costo diario del depósito destino
        Double costoEstadia = 0.0;
        if (tramo.getDepositoDestino() != null && 
            tramo.getFechaHoraLlegadaDeposito() != null && 
            tramo.getRuta() != null) {
            
            // Buscar el siguiente tramo para obtener su fecha de inicio (salida del depósito)
            Tramo tramoSiguiente = encontrarTramoSiguiente(tramo);
            if (tramoSiguiente != null && tramoSiguiente.getFechaHoraInicio() != null) {
                LocalDateTime fechaLlegada = LocalDateTime.parse(
                    tramo.getFechaHoraLlegadaDeposito(), 
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                );
                LocalDateTime fechaSalida = LocalDateTime.parse(
                    tramoSiguiente.getFechaHoraInicio(), 
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                );
                
                costoEstadia = calcularCostoEstadia(
                    fechaLlegada, 
                    fechaSalida, 
                    tramo.getDepositoDestino().getCostoEstadiaDiario()
                );
            }
        }
        
        Double costoTotal = cargoGestion + costoKilometraje + costoCombustible + costoEstadia;
        
        log.info("Costo real calculado: ${} (Gestión: ${}, Km camión: ${}, Combustible: ${}, Estadía: ${})", 
                costoTotal, cargoGestion, costoKilometraje, costoCombustible, costoEstadia);
        
        return costoTotal;
    }
    
    /**
     * Encuentra el tramo siguiente en la ruta
     */
    private Tramo encontrarTramoSiguiente(Tramo tramoActual) {
        if (tramoActual.getRuta() == null || tramoActual.getRuta().getTramos() == null) {
            return null;
        }
        
        java.util.List<Tramo> tramos = tramoActual.getRuta().getTramos();
        for (int i = 0; i < tramos.size() - 1; i++) {
            if (tramos.get(i).getId().equals(tramoActual.getId())) {
                return tramos.get(i + 1);
            }
        }
        return null;
    }

    /**
     * Calcula el costo de estadía en depósito
     * Costo = días de estadía × costo diario del depósito
     */
    public Double calcularCostoEstadia(LocalDateTime fechaEntrada, LocalDateTime fechaSalida, Integer costoDiario) {
        if (fechaEntrada == null || fechaSalida == null) {
            return 0.0;
        }
        
        Duration duracion = Duration.between(fechaEntrada, fechaSalida);
        long dias = duracion.toDays();
        if (dias == 0 && duracion.toHours() > 0) {
            dias = 1; // Se cobra al menos 1 día
        }
        
        Double costo = (double) dias * costoDiario;
        log.info("Costo de estadía: {} días × ${} = ${}", dias, costoDiario, costo);
        
        return costo;
    }

    /**
     * Calcula el costo total de una ruta sumando todos los tramos y estadías
     */
    public Double calcularCostoTotalRuta(List<Tramo> tramos) {
        Double costoTotal = 0.0;
        
        for (Tramo tramo : tramos) {
            if (tramo.getCostoReal() != null) {
                costoTotal += tramo.getCostoReal();
            }
        }
        
        log.info("Costo total de la ruta: ${} ({} tramos)", costoTotal, tramos.size());
        return costoTotal;
    }

    /**
     * Obtiene la tarifa vigente actual
     */
    public Tarifa obtenerTarifaVigente() {
        List<Tarifa> tarifas = tarifaRepository.findAll();
        
        if (tarifas.isEmpty()) {
            return null;
        }
        
        // Por ahora retornamos la primera, luego se puede filtrar por fechas
        return tarifas.get(0);
    }
}
