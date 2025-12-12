package ar.edu.utn.frc.gateway.filters;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Filtro global para propagar el token de autenticación (JWT)
 * desde el cliente hacia los microservicios backend.
 */
@Component
public class AuthTokenPropagationFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // Obtener el header Authorization de la petición entrante
        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            // Propagar el token al microservicio downstream
            ServerWebExchange mutatedExchange = exchange.mutate()
                .request(r -> r.header(HttpHeaders.AUTHORIZATION, authHeader))
                .build();
            
            return chain.filter(mutatedExchange);
        }
        
        // Si no hay token, continuar con la petición original
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        // Ejecutar este filtro antes que otros (orden bajo = prioridad alta)
        return -100;
    }
}
