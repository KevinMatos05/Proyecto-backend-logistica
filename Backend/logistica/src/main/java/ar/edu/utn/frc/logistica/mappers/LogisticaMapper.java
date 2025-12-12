package ar.edu.utn.frc.logistica.mappers;

import ar.edu.utn.frc.logistica.dtos.*;
import ar.edu.utn.frc.logistica.entities.Camion;
import ar.edu.utn.frc.logistica.entities.Deposito;
import ar.edu.utn.frc.logistica.entities.Ruta;
import ar.edu.utn.frc.logistica.entities.Tarifa;
import ar.edu.utn.frc.logistica.entities.Tramo;

// Mapper para convertir entre entidades y DTOs en el módulo de logística
// Permite transformar objetos de dominio a representaciones adecuadas para la capa de presentación y viceversa
public class LogisticaMapper {
    
    private LogisticaMapper() {
        throw new IllegalStateException("Utility class");
    }

    // ==================== Entity to DTO ====================
    
    // Convierte una entidad Camion a su correspondiente DTO CamionResponseDTO
    public static CamionResponseDTO toCamionDTO(Camion camion) {
        return CamionResponseDTO.builder()
                .id(camion.getId())
                .dominio(camion.getDominio())
                .nombreTransportista(camion.getNombreTransportista())
                .telefono(camion.getTelefono())
                .capacidadPeso(camion.getCapacidadPeso())
                .capacidadVolumen(camion.getCapacidadVolumen())
                .disponibilidad(camion.getDisponibilidad())
                .consumoCombustible(camion.getConsumoCombustible())
                .costoKm(camion.getCostoKm())
                .tarifa(camion.getTarifa() != null ? toTarifaDTO(camion.getTarifa()) : null)
                .build();
    }

    public static DepositoResponseDTO toDepositoDTO(Deposito deposito) {
        return DepositoResponseDTO.builder()
                .id(deposito.getId())
                .nombre(deposito.getNombre())
                .direccion(deposito.getDireccion())
                .latitud(deposito.getLatitud())
                .longitud(deposito.getLongitud())
                .costoEstadiaDiario(deposito.getCostoEstadiaDiario())
                .build();
    }
    // Convierte una entidad Ruta a su correspondiente DTO RutaResponseDTO
    public static RutaResponseDTO toRutaDTO(Ruta ruta) {
        return RutaResponseDTO.builder()
                .id(ruta.getId())
                .cantidadTramos(ruta.getCantidadTramos())
                .cantidadDepositos(ruta.getCantidadDepositos())
                .fechaCreacion(ruta.getFechaCreacion())
                .fechaActualizacion(ruta.getFechaActualizacion())
                .tramos(ruta.getTramos() != null ? 
                    ruta.getTramos().stream()
                        .map(LogisticaMapper::toTramoDTO)
                        .collect(java.util.stream.Collectors.toList()) 
                    : new java.util.ArrayList<>())
                .build();
    }

    public static TramoResponseDTO toTramoDTO(Tramo tramo) {
        return TramoResponseDTO.builder()
                .id(tramo.getId())
                .rutaId(tramo.getRuta() != null ? tramo.getRuta().getId() : null)
                .camionId(tramo.getCamion() != null ? tramo.getCamion().getId() : null)
                .origenLat(tramo.getOrigenLat())
                .origenLong(tramo.getOrigenLong())
                .destinoLat(tramo.getDestinoLat())
                .destinoLong(tramo.getDestinoLong())
                .tipo(tramo.getTipo())
                .estado(tramo.getEstado())
                .costoAproximado(tramo.getCostoAproximado())
                .costoReal(tramo.getCostoReal())
                .fechaHoraInicio(tramo.getFechaHoraInicio())
                .fechaHoraFin(tramo.getFechaHoraFin())
                .depositoOrigenId(tramo.getDepositoOrigen() != null ? tramo.getDepositoOrigen().getId() : null)
                .depositoDestinoId(tramo.getDepositoDestino() != null ? tramo.getDepositoDestino().getId() : null)
                .build();
    }

    public static TarifaResponseDTO toTarifaDTO(Tarifa tarifa) {
        return TarifaResponseDTO.builder()
                .id(tarifa.getId())
                .costoKmBase(tarifa.getCostoKmBase())
                .valorLitroCombustible(tarifa.getValorLitroCombustible())
                .cargoGestionPorTramo(tarifa.getCargoGestionPorTramo())
                .fechaVigenciaDesde(tarifa.getFechaVigenciaDesde())
                .fechaVigenciaHasta(tarifa.getFechaVigenciaHasta())
                .build();
    }

    // ==================== DTO to Entity ====================
    
    public static Deposito toDeposito(CrearDepositoDTO dto) {
        return Deposito.builder()
                .nombre(dto.getNombre())
                .direccion(dto.getDireccion())
                .latitud(dto.getLatitud())
                .longitud(dto.getLongitud())
                .costoEstadiaDiario(dto.getCostoEstadiaDiario())
                .build();
    }

    public static Tarifa toTarifa(CrearTarifaDTO dto) {
        return Tarifa.builder()
                .costoKmBase(dto.getCostoKmBase())
                .valorLitroCombustible(dto.getValorLitroCombustible())
                .cargoGestionPorTramo(dto.getCargoGestionPorTramo())
                .fechaVigenciaDesde(dto.getFechaVigenciaDesde())
                .fechaVigenciaHasta(dto.getFechaVigenciaHasta())
                .build();
    }
}

