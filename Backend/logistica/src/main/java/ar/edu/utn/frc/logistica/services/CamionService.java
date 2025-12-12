package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.clients.PedidosClient;
import ar.edu.utn.frc.logistica.dtos.CamionRequestDTO;
import ar.edu.utn.frc.logistica.dtos.ContenedorExternoDTO;
import ar.edu.utn.frc.logistica.entities.Camion;
import ar.edu.utn.frc.logistica.entities.Tarifa;
import ar.edu.utn.frc.logistica.dtos.ValidacionCapacidadResponse;
import ar.edu.utn.frc.logistica.repositories.CamionRepository;
import ar.edu.utn.frc.logistica.repositories.TarifaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CamionService {

    private final CamionRepository camionRepository;
    private final TarifaRepository tarifaRepository;
    private final PedidosClient pedidosClient;
    
    @SuppressWarnings("null")
    public ValidacionCapacidadResponse validarCapacidad(Long camionId, Long contenedorId) {
        log.info("Validando capacidad de camión {} para contenedor {}", camionId, contenedorId);
        
        // Buscar camión
        Camion camion = camionRepository.findById(camionId)
            .orElseThrow(() -> new RuntimeException("Camión no encontrado con ID: " + camionId));
        
        // Obtener contenedor desde microservicio de pedidos
        ContenedorExternoDTO contenedor;
        try {
            contenedor = pedidosClient.obtenerContenedor(contenedorId);
        } catch (Exception e) {
            log.error("Error al obtener contenedor: {}", e.getMessage());
            return ValidacionCapacidadResponse.builder()
                .esApto(false)
                .mensaje("No se pudo obtener información del contenedor: " + e.getMessage())
                .build();
        }
        
        try {
            boolean esApto = camion.esAptoPara(contenedor);
            String mensaje = esApto ? 
                "El camión puede transportar el contenedor" : 
                "El camión no puede transportar el contenedor por limitaciones de capacidad o disponibilidad";
                
            log.info("Resultado validación: {}", mensaje);
            return ValidacionCapacidadResponse.builder()
                .esApto(esApto)
                .mensaje(mensaje)
                .build();
                
        } catch (IllegalArgumentException e) {
            log.warn("Error de validación: {}", e.getMessage());
            return ValidacionCapacidadResponse.builder()
                .esApto(false)
                .mensaje("Error de validación: " + e.getMessage())
                .build();
        } catch (Exception e) {
            log.error("Error inesperado: {}", e.getMessage());
            return ValidacionCapacidadResponse.builder()
                .esApto(false)
                .mensaje("Error inesperado: " + e.getMessage())
                .build();
        }
    }

    @SuppressWarnings("null")
    public ValidacionCapacidadResponse validarCapacidadDirecta(Long camionId, Double peso, Double volumen) {
        log.info("Validando capacidad de camión {} para peso {} y volumen {}", camionId, peso, volumen);
        
        // Buscar camión
        Camion camion = camionRepository.findById(camionId)
            .orElseThrow(() -> new RuntimeException("Camión no encontrado con ID: " + camionId));
        
        try {
            // Verificar si está disponible
            if (camion.getDisponibilidad() == null || !camion.getDisponibilidad()) {
                return ValidacionCapacidadResponse.builder()
                    .esApto(false)
                    .mensaje("El camión no está disponible actualmente")
                    .build();
            }
            
            // Convertir capacidades de Integer a Double
            Double capacidadPesoDouble = camion.getCapacidadPeso() != null ? 
                camion.getCapacidadPeso().doubleValue() : 0.0;
            Double capacidadVolumenDouble = camion.getCapacidadVolumen() != null ? 
                camion.getCapacidadVolumen().doubleValue() : 0.0;
            
            // Verificar capacidad de peso
            if (peso > capacidadPesoDouble) {
                return ValidacionCapacidadResponse.builder()
                    .esApto(false)
                    .mensaje(String.format("El peso excede la capacidad del camión. Capacidad: %.2f kg, Peso contenedor: %.2f kg", 
                        capacidadPesoDouble, peso))
                    .build();
            }
            
            // Verificar capacidad de volumen
            if (volumen > capacidadVolumenDouble) {
                return ValidacionCapacidadResponse.builder()
                    .esApto(false)
                    .mensaje(String.format("El volumen excede la capacidad del camión. Capacidad: %.2f m³, Volumen contenedor: %.2f m³", 
                        capacidadVolumenDouble, volumen))
                    .build();
            }
            
            return ValidacionCapacidadResponse.builder()
                .esApto(true)
                .mensaje(String.format("El camión puede transportar el contenedor. Capacidad peso: %.2f/%.2f kg, Capacidad volumen: %.2f/%.2f m³",
                    peso, capacidadPesoDouble, volumen, capacidadVolumenDouble))
                .build();
                
        } catch (Exception e) {
            log.error("Error inesperado al validar capacidad", e);
            return ValidacionCapacidadResponse.builder()
                .esApto(false)
                .mensaje("Error inesperado: " + e.getMessage())
                .build();
        }
    }
    public List<Camion> findAll() {
        return camionRepository.findAll();
    }

    @SuppressWarnings("null")
    public Camion findById(Long id) {
        Optional<Camion> camion = camionRepository.findById(id);
        return camion.orElse(null);
    }

    @SuppressWarnings("null")
    public Camion save(Camion camion) {
        return camionRepository.save(camion);
    }

    @SuppressWarnings("null")
    public Camion createCamion(CamionRequestDTO dto) {
        // Validar capacidades
        validarCapacidades(dto.getCapacidadPeso(), dto.getCapacidadVolumen(), dto.getConsumoCombustible());
        
        // Buscar la tarifa
        Tarifa tarifa = tarifaRepository.findById(dto.getTarifaId())
            .orElseThrow(() -> new RuntimeException("Tarifa no encontrada con ID: " + dto.getTarifaId()));
        
        // Crear el camión
        Camion camion = Camion.builder()
            .dominio(dto.getDominio())
            .nombreTransportista(dto.getNombreTransportista())
            .telefono(dto.getTelefono())
            .capacidadPeso(dto.getCapacidadPeso())
            .capacidadVolumen(dto.getCapacidadVolumen())
            .disponibilidad(dto.getDisponibilidad() != null ? dto.getDisponibilidad() : true)
            .consumoCombustible(dto.getConsumoCombustible())
            .costoKm(dto.getCostoKm())
            .tarifa(tarifa)
            .build();
        
        log.info("Camión creado exitosamente: {} - Capacidad: {} kg, {} m³", 
            camion.getDominio(), camion.getCapacidadPeso(), camion.getCapacidadVolumen());
        
        return camionRepository.save(camion);
    }
    
    private void validarCapacidades(Integer capacidadPeso, Integer capacidadVolumen, Double consumoCombustible) {
        // Validar que las capacidades sean razonables
        if (capacidadPeso <= 0) {
            throw new IllegalArgumentException("La capacidad de peso debe ser mayor a 0 kg");
        }
        
        if (capacidadVolumen <= 0) {
            throw new IllegalArgumentException("La capacidad de volumen debe ser mayor a 0 m³");
        }
        
        if (consumoCombustible <= 0) {
            throw new IllegalArgumentException("El consumo de combustible debe ser mayor a 0 L/km");
        }
        
        // Validar rangos razonables para un camión de carga
        if (capacidadPeso > 50000) {
            throw new IllegalArgumentException("La capacidad de peso no puede exceder 50,000 kg (límite legal típico)");
        }
        
        if (capacidadVolumen > 200) {
            throw new IllegalArgumentException("La capacidad de volumen no puede exceder 200 m³ (límite típico para camiones)");
        }
        
        if (consumoCombustible > 100) {
            throw new IllegalArgumentException("El consumo de combustible parece excesivo (>100 L/km)");
        }
        
        // Validar relación peso/volumen (densidad mínima razonable)
        double densidad = capacidadPeso.doubleValue() / capacidadVolumen.doubleValue();
        if (densidad < 1) {
            log.warn("Camión con densidad muy baja: {} kg/m³ - Posible error en los datos", densidad);
        }
        
        if (densidad > 2000) {
            throw new IllegalArgumentException(
                String.format("Relación peso/volumen inválida: %.2f kg/m³. Parece un error en los datos.", densidad)
            );
        }
    }

    @SuppressWarnings("null")
    public Camion updateCamion(Long id, CamionRequestDTO dto) {
        // Verificar que el camión existe
        Camion camionExistente = camionRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Camión no encontrado con ID: " + id));
        
        // Validar nuevas capacidades
        validarCapacidades(dto.getCapacidadPeso(), dto.getCapacidadVolumen(), dto.getConsumoCombustible());
        
        // Buscar la nueva tarifa
        Tarifa tarifa = tarifaRepository.findById(dto.getTarifaId())
            .orElseThrow(() -> new RuntimeException("Tarifa no encontrada con ID: " + dto.getTarifaId()));
        
        // Actualizar el camión
        camionExistente.setDominio(dto.getDominio());
        camionExistente.setNombreTransportista(dto.getNombreTransportista());
        camionExistente.setTelefono(dto.getTelefono());
        camionExistente.setCapacidadPeso(dto.getCapacidadPeso());
        camionExistente.setCapacidadVolumen(dto.getCapacidadVolumen());
        camionExistente.setDisponibilidad(dto.getDisponibilidad());
        camionExistente.setConsumoCombustible(dto.getConsumoCombustible());
        camionExistente.setCostoKm(dto.getCostoKm());
        camionExistente.setTarifa(tarifa);
        
        log.info("Camión actualizado: {} - Nueva capacidad: {} kg, {} m³", 
            camionExistente.getDominio(), camionExistente.getCapacidadPeso(), camionExistente.getCapacidadVolumen());
        
        return camionRepository.save(camionExistente);
    }

    @SuppressWarnings("null")
    public void deleteById(Long id) {
        camionRepository.deleteById(id);
    }
}
