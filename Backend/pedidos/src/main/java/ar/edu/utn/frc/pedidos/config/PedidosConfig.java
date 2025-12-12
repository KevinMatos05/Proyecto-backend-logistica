package ar.edu.utn.frc.pedidos.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.web.client.RestTemplate;

@Configuration
@ComponentScan(basePackages = "ar.edu.utn.frc.pedidos")
@EntityScan(basePackages = "ar.edu.utn.frc.pedidos.entities")
@EnableJpaRepositories(basePackages = "ar.edu.utn.frc.pedidos.repositories")
public class PedidosConfig {
    // Esta clase es una configuración de Spring que escanea y habilita los componentes del módulo pedidos
    
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}