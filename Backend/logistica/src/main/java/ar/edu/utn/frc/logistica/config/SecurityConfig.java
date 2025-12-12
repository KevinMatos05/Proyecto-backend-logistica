package ar.edu.utn.frc.logistica.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuración de seguridad para el servicio de logística
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * FilterChain para Swagger y endpoints públicos - SIN OAuth2
     */
    @Bean
    @org.springframework.core.annotation.Order(1)
    public SecurityFilterChain publicSecurityFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/swagger-ui.html", "/swagger-ui/**", "/api-docs", "/api-docs/**", 
                             "/swagger-resources/**", "/webjars/**", "/actuator/**")
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.disable());
        
        return http.build();
    }

    /**
     * FilterChain principal para API - CON OAuth2
     */
    @Bean
    @org.springframework.core.annotation.Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.disable())
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Geocoding - Público para llamadas internas entre microservicios
                .requestMatchers("/api/geocoding/**").permitAll()
                
                // Ciudades - Solo lectura pública (para referencias)
                .requestMatchers(HttpMethod.GET, "/api/ciudades/**").permitAll()
                
                // Estimaciones y cálculos - Público para llamadas internas
                .requestMatchers("/api/estimaciones/**").permitAll()
                .requestMatchers("/api/rutas-calculo/**").permitAll()
                
                // RUTAS PÚBLICAS - DEBEN IR ANTES DE LAS REGLAS RESTRICTIVAS
                .requestMatchers("/api/rutas").permitAll() // Permitir GET con parámetros (estimaciones)
                .requestMatchers("/api/rutas/opciones-estrategicas/**").permitAll() // Heurística pública (con **)
                .requestMatchers(HttpMethod.POST, "/api/rutas/creacion-con-depositos").permitAll() // Uso interno
                
                // ===== SEGURIDAD CON ROLES ACTIVADA =====
                // Endpoint temporal de desarrollo - Solo OPERADOR
                .requestMatchers(HttpMethod.DELETE, "/api/rutas/solicitud/*").hasRole("OPERADOR")
                // Tarifas - Solo OPERADOR puede gestionar
                .requestMatchers("/api/tarifas/**").hasRole("OPERADOR")
                
                // Camiones - Solo OPERADOR puede gestionar
                .requestMatchers("/api/camiones/**").hasRole("OPERADOR")
                
                // Depósitos - Solo OPERADOR puede gestionar
                .requestMatchers("/api/depositos/**").hasRole("OPERADOR")
                
                // Rutas y Tramos - OPERADOR y TRANSPORTISTA
                .requestMatchers(HttpMethod.GET, "/api/rutas/**").hasAnyRole("OPERADOR", "TRANSPORTISTA")
                .requestMatchers(HttpMethod.POST, "/api/rutas/**").hasRole("OPERADOR")
                .requestMatchers(HttpMethod.PUT, "/api/rutas/**").hasRole("OPERADOR")
                .requestMatchers(HttpMethod.DELETE, "/api/rutas/**").hasRole("OPERADOR")
                
                .requestMatchers(HttpMethod.GET, "/api/tramos/**").hasAnyRole("OPERADOR", "TRANSPORTISTA")
                .requestMatchers("/api/tramos/*/asignacion-camion/*").hasRole("OPERADOR")
                .requestMatchers("/api/tramos/*/inicio").hasRole("TRANSPORTISTA")
                .requestMatchers("/api/tramos/*/finalizacion").hasRole("TRANSPORTISTA")
                
                // Todo lo demás requiere autenticación
                .anyRequest().authenticated()
            )
            // OAuth2 Resource Server con JWT
            .oauth2ResourceServer(oauth2 -> 
                oauth2.jwt(jwt -> jwt
                    .jwtAuthenticationConverter(jwtAuthenticationConverter())
                    .decoder(jwtDecoder())
                )
            );
        
        return http.build();
    }

    @org.springframework.beans.factory.annotation.Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}")
    private String jwkSetUri;

    /**
     * Decoder personalizado que no valida el issuer (necesario para Docker)
     */
    @Bean
    public org.springframework.security.oauth2.jwt.JwtDecoder jwtDecoder() {
        org.springframework.security.oauth2.jwt.NimbusJwtDecoder jwtDecoder = 
            org.springframework.security.oauth2.jwt.NimbusJwtDecoder
                .withJwkSetUri(jwkSetUri)
                .build();
        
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
