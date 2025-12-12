package ar.edu.utn.frc.logistica.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.web.client.RestTemplate;

@Configuration
@EntityScan(basePackages = "ar.edu.utn.frc.logistica.entities")
@EnableJpaRepositories(basePackages = "ar.edu.utn.frc.logistica.repositories")
public class LogisticaConfig {
    // Esta clase es una configuración de Spring que escanea y habilita los componentes del módulo logistica
    
    /**
     * Bean de RestTemplate para consumir APIs externas (Nominatim, etc.)
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
    
    /**
     * Bean de ObjectMapper para parsear JSON (Nominatim, etc.)
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}