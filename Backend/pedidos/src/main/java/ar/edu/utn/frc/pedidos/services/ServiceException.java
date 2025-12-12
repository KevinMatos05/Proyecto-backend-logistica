package ar.edu.utn.frc.pedidos.services;
// Excepción personalizada para manejar errores en los servicios
public class ServiceException extends Exception {
    public ServiceException(String msg) {
        super(msg);
    }
}