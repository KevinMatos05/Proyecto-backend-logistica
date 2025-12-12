package ar.edu.utn.frc.gateway.controllers;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Controller para health checks y información del Gateway
 */
@RestController
@RequestMapping("/api")
@Slf4j
public class GatewayController {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${server.port}")
    private int serverPort;

    @Value("${microservices.pedidos.url}")
    private String pedidosUrl;

    @Value("${microservices.logistica.url}")
    private String logisticaUrl;

    /**
     * Endpoint de health check básico
     */
    @GetMapping("/health")
    public Mono<HealthResponse> health() {
        log.debug("Health check solicitado");
        
        return Mono.just(HealthResponse.builder()
            .status("UP")
            .service(applicationName)
            .port(serverPort)
            .timestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
            .build());
    }

    /**
     * Información del Gateway y servicios configurados
     */
    @GetMapping("/info")
    public Mono<Map<String, Object>> info() {
        log.debug("Info solicitada");
        
        Map<String, Object> info = new HashMap<>();
        info.put("service", applicationName);
        info.put("port", serverPort);
        info.put("version", "1.0.0");
        info.put("description", "API Gateway para TPI Backend de Aplicaciones");
        
        Map<String, String> microservices = new HashMap<>();
        microservices.put("pedidos", pedidosUrl);
        microservices.put("logistica", logisticaUrl);
        info.put("microservices", microservices);
        
        Map<String, String> routes = new HashMap<>();
        routes.put("/pedidos/**", "Microservicio de Pedidos (Solicitudes, Clientes, Contenedores)");
        routes.put("/logistica/**", "Microservicio de Logística (Rutas, Tramos, Camiones, Tarifas)");
        info.put("routes", routes);
        
        info.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        
        return Mono.just(info);
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    static class HealthResponse {
        private String status;
        private String service;
        private int port;
        private String timestamp;
    }
}
