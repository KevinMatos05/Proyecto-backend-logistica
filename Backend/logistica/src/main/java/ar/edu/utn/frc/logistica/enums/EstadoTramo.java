package ar.edu.utn.frc.logistica.enums;

/**
 * Estados posibles de un tramo de ruta
 */
public enum EstadoTramo {
    ESTIMADO("Tramo estimado, pendiente de asignación"),
    ASIGNADO("Camión asignado, pendiente de inicio"),
    INICIADO("Tramo en curso"),
    FINALIZADO("Tramo completado");

    private final String descripcion;

    EstadoTramo(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Valida si la transición de estado es permitida
     */
    public boolean puedeTransicionarA(EstadoTramo nuevoEstado) {
        switch (this) {
            case ESTIMADO:
                return nuevoEstado == ASIGNADO;
            case ASIGNADO:
                return nuevoEstado == INICIADO;
            case INICIADO:
                return nuevoEstado == FINALIZADO;
            case FINALIZADO:
                return false; // Estado final
            default:
                return false;
        }
    }
}
