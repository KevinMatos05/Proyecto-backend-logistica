package ar.edu.utn.frc.gateway.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de rutas del API Gateway
 * Define el enrutamiento hacia los microservicios backend
 */
@Configuration
@Slf4j
public class GatewayConfig {

    @Value("${microservices.pedidos.url:http://localhost:8082}")
    private String pedidosServiceUrl;

    @Value("${microservices.logistica.url:http://localhost:8081}")
    private String logisticaServiceUrl;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        log.info("Configurando rutas del Gateway");
        log.info("Pedidos Service URL: {}", pedidosServiceUrl);
        log.info("Logística Service URL: {}", logisticaServiceUrl);

        return builder.routes()
            // ===== Rutas para microservicio de PEDIDOS (Clientes, Contenedores, Solicitudes) =====
            .route("pedidos_clientes", r -> r
                .path("/api/clientes/**")
                .filters(f -> f
                    .rewritePath("/api/clientes/(?<segment>.*)", "/api/clientes/${segment}")
                    .addRequestHeader("X-Gateway", "API-Gateway")
                )
                .uri(pedidosServiceUrl)
            )
            .route("pedidos_contenedores", r -> r
                .path("/api/contenedores/**")
                .filters(f -> f
                    .rewritePath("/api/contenedores/(?<segment>.*)", "/api/contenedores/${segment}")
                    .addRequestHeader("X-Gateway", "API-Gateway")
                )
                .uri(pedidosServiceUrl)
            )
            .route("pedidos_solicitudes", r -> r
                .path("/api/solicitudes/**")
                .filters(f -> f
                    .rewritePath("/api/solicitudes/(?<segment>.*)", "/api/solicitudes/${segment}")
                    .addRequestHeader("X-Gateway", "API-Gateway")
                )
                .uri(pedidosServiceUrl)
            )
            
            // ===== Rutas para microservicio de LOGÍSTICA (Camiones, Depósitos, Rutas, Tramos, Tarifas) =====
            .route("logistica_camiones", r -> r
                .path("/api/camiones/**")
                .filters(f -> f
                    .rewritePath("/api/camiones/(?<segment>.*)", "/api/camiones/${segment}")
                    .addRequestHeader("X-Gateway", "API-Gateway")
                )
                .uri(logisticaServiceUrl)
            )
            .route("logistica_depositos", r -> r
                .path("/api/depositos/**")
                .filters(f -> f
                    .rewritePath("/api/depositos/(?<segment>.*)", "/api/depositos/${segment}")
                    .addRequestHeader("X-Gateway", "API-Gateway")
                )
                .uri(logisticaServiceUrl)
            )
            .route("logistica_rutas", r -> r
                .path("/api/rutas/**")
                .filters(f -> f
                    .rewritePath("/api/rutas/(?<segment>.*)", "/api/rutas/${segment}")
                    .addRequestHeader("X-Gateway", "API-Gateway")
                )
                .uri(logisticaServiceUrl)
            )
            .route("logistica_tramos", r -> r
                .path("/api/tramos/**")
                .filters(f -> f
                    .rewritePath("/api/tramos/(?<segment>.*)", "/api/tramos/${segment}")
                    .addRequestHeader("X-Gateway", "API-Gateway")
                )
                .uri(logisticaServiceUrl)
            )
            .route("logistica_tarifas", r -> r
                .path("/api/tarifas/**")
                .filters(f -> f
                    .rewritePath("/api/tarifas/(?<segment>.*)", "/api/tarifas/${segment}")
                    .addRequestHeader("X-Gateway", "API-Gateway")
                )
                .uri(logisticaServiceUrl)
            )
            
            // ===== Health Check del Gateway =====
            .route("actuator_route", r -> r
                .path("/actuator/**")
                .uri("forward:///actuator")
            )
            
            .build();
    }
}
