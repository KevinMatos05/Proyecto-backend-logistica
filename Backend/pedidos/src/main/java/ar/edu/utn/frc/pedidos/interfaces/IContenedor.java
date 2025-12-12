package ar.edu.utn.frc.pedidos.interfaces;

/**
 * Interfaz que define los métodos necesarios para validar la capacidad de carga
 */
public interface IContenedor {
    Double getPeso();
    Double getVolumen();
    String getIdentificacion();
}