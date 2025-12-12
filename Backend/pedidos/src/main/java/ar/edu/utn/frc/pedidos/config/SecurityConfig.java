package ar.edu.utn.frc.pedidos.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Deshabilitar CSRF para API REST
            .csrf(csrf -> csrf.disable())
            
            // Configurar sesiones como STATELESS (sin estado)
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            
            // Configurar autorización de endpoints
            .authorizeHttpRequests(auth -> auth
                // Endpoints públicos (Swagger, Actuator) - DEBEN IR PRIMERO
                .requestMatchers(
                    "/swagger-ui/**", 
                    "/v3/api-docs/**",
                    "/swagger-ui.html",
                    "/api-docs/**",
                    "/swagger-resources/**",
                    "/webjars/**",
                    "/actuator/**"
                ).permitAll()
                
                // Endpoints INTERNOS (llamados desde logistica-service) - SIN AUTENTICACIÓN
                .requestMatchers(HttpMethod.PUT, "/api/solicitudes/*/estado").permitAll()
                .requestMatchers(HttpMethod.PUT, "/api/solicitudes/*/finalizacion").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/contenedores/*").permitAll() // Para validación de capacidad
                .requestMatchers(HttpMethod.PUT, "/api/contenedores/*/estado").permitAll()
                
                // Solicitudes - CLIENTE puede crear y programar, todos pueden ver
                .requestMatchers(HttpMethod.GET, "/api/solicitudes").hasAnyRole("CLIENTE", "OPERADOR")
                .requestMatchers(HttpMethod.GET, "/api/solicitudes/*").hasAnyRole("CLIENTE", "OPERADOR")
                .requestMatchers(HttpMethod.GET, "/api/solicitudes/*/rutas-tentativas").hasAnyRole("CLIENTE", "OPERADOR")
                .requestMatchers(HttpMethod.POST, "/api/solicitudes").hasAnyRole("CLIENTE", "OPERADOR")
                .requestMatchers(HttpMethod.PUT, "/api/solicitudes/*/programacion").hasAnyRole("CLIENTE", "OPERADOR")
                .requestMatchers(HttpMethod.GET, "/api/solicitudes/seguimiento/**").hasAnyRole("CLIENTE", "OPERADOR")
                .requestMatchers(HttpMethod.PUT, "/api/solicitudes/*/asignacion-ruta").hasRole("OPERADOR")
                
                // Clientes - Solo OPERADOR
                .requestMatchers("/api/clientes/**").hasRole("OPERADOR")
                
                // Contenedores - OPERADOR y CLIENTE (consulta)
                .requestMatchers(HttpMethod.GET, "/api/contenedores/**").hasAnyRole("CLIENTE", "OPERADOR")
                .requestMatchers(HttpMethod.POST, "/api/contenedores/**").hasRole("OPERADOR")
                .requestMatchers(HttpMethod.PUT, "/api/contenedores/**").hasRole("OPERADOR")
                .requestMatchers(HttpMethod.DELETE, "/api/contenedores/**").hasRole("OPERADOR")
                
                // Resto de endpoints requieren autenticación
                .anyRequest().authenticated()
            )
            
            // Configurar OAuth2 Resource Server con JWT
            .oauth2ResourceServer(oauth2 -> 
                oauth2.jwt(jwt -> jwt
                    .jwtAuthenticationConverter(jwtAuthenticationConverter())
                    .decoder(jwtDecoder())  // Usar decoder personalizado
                )
            );
        
        return http.build();
    }
    
    /**
     * Decoder personalizado que no valida el issuer (necesario para Docker)
     */
    @Bean
    public org.springframework.security.oauth2.jwt.JwtDecoder jwtDecoder() {
        // Crear decoder que NO valide el issuer
        org.springframework.security.oauth2.jwt.NimbusJwtDecoder jwtDecoder = 
            org.springframework.security.oauth2.jwt.NimbusJwtDecoder
                .withJwkSetUri("http://keycloak:8080/realms/logistica-realm/protocol/openid-connect/certs")
                .build();
        
        // Crear un validator que SOLO valide la expiración, NO el issuer
        org.springframework.security.oauth2.jwt.JwtTimestampValidator timestampValidator = 
            new org.springframework.security.oauth2.jwt.JwtTimestampValidator();
        
        jwtDecoder.setJwtValidator(timestampValidator);
        
        return jwtDecoder;
    }

    /**
     * Converter para extraer roles de los claims del JWT de Keycloak
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        // Custom converter para extraer roles de realm_access
        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(jwt -> {
            var authorities = new java.util.ArrayList<org.springframework.security.core.GrantedAuthority>();
            
            // Extraer roles de realm_access.roles
            var realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess != null && realmAccess.containsKey("roles")) {
                @SuppressWarnings("unchecked")
                var roles = (java.util.List<String>) realmAccess.get("roles");
                for (String role : roles) {
                    authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + role));
                }
            }
            
            return authorities;
        });
        
        return jwtAuthenticationConverter;
    }
}
