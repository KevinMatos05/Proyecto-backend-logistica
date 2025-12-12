package ar.edu.utn.frc.logistica.interfaces;

/**
 * Interfaz que define los métodos necesarios para validar la capacidad de carga
 */
public interface IContenedor {
    Double getPeso();
    Double getVolumen();
    String getIdentificacion();
}