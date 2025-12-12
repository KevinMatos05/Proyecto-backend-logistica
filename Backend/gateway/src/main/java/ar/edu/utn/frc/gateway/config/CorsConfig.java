package ar.edu.utn.frc.gateway.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Configuración CORS para el API Gateway
 * Permite peticiones desde clientes web (React, Angular, etc.)
 */
@Configuration
@Slf4j
public class CorsConfig {

    @Bean
    public CorsWebFilter corsWebFilter() {
        log.info("Configurando CORS para el Gateway");
        
        CorsConfiguration corsConfig = new CorsConfiguration();
        
        // Orígenes permitidos (agregar URLs del frontend en producción)
        corsConfig.setAllowedOrigins(List.of(
            "http://localhost:3000",     // React default
            "http://localhost:4200",     // Angular default
            "http://localhost:5173",     // Vite default
            "http://localhost:8080"      // Gateway mismo
        ));
        
        // Métodos HTTP permitidos
        corsConfig.setAllowedMethods(Arrays.asList(
            "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"
        ));
        
        // Headers permitidos
        corsConfig.setAllowedHeaders(List.of("*"));
        
        // Permitir credenciales (cookies, authorization headers)
        corsConfig.setAllowCredentials(true);
        
        // Tiempo de cache para preflight requests (en segundos)
        corsConfig.setMaxAge(3600L);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfig);
        
        return new CorsWebFilter(source);
    }
}
