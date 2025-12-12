package ar.edu.utn.frc.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway - Punto de entrada único para el sistema de logística
 * 
 * Puerto: 8080
 * Rutas:
 *  - /pedidos/** → http://localhost:8082
 *  - /logistica/** → http://localhost:8081
 */
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
