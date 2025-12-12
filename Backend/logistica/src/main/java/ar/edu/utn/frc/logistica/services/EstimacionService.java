package ar.edu.utn.frc.logistica.services;

import ar.edu.utn.frc.logistica.dtos.OsrmResponseDTO;
import ar.edu.utn.frc.logistica.dtos.RutaCalculadaDTO;
import ar.edu.utn.frc.logistica.repositories.DepositoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;

/**
 * Servicio de estimación de distancias y tiempos usando OSRM
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EstimacionService {

    private final WebClient.Builder webClientBuilder;
    private final CalculoCostoService calculoCostoService;
    private final DepositoRepository depositoRepository;
    
    @Value("${osrm.service.url:http://localhost:5000}")
    private String osrmServiceUrl;
    
    private static final double VELOCIDAD_PROMEDIO_KM_H = 60.0;
    private static final double HORAS_PARADA_DEPOSITO = 2.0;

    public RutaCalculadaDTO calcularRutaReal(
            Double longitudOrigen, Double latitudOrigen,
            Double longitudDestino, Double latitudDestino) {
        
        try {
            log.info("Calculando ruta con OSRM: ({},{}) → ({},{})", 
                longitudOrigen, latitudOrigen, longitudDestino, latitudDestino);
            
            // Construir URL para OSRM (formato: long,lat;long,lat)
            String coordenadas = String.format("%f,%f;%f,%f",
                longitudOrigen, latitudOrigen, longitudDestino, latitudDestino);
            
            String url = String.format("%s/route/v1/driving/%s?overview=full&geometries=geojson", 
                osrmServiceUrl, coordenadas);
            
            log.debug("URL OSRM: {}", url);
            
            // Llamar a OSRM
            @SuppressWarnings("null")
            OsrmResponseDTO response = webClientBuilder.build()
                .get()
                .uri(url)
                .retrieve()
                .bodyToMono(OsrmResponseDTO.class)
                .timeout(Duration.ofSeconds(10))
                .block();
            
            if (response == null || !"Ok".equals(response.getCode())) {
                log.error("OSRM retornó código no exitoso: {}", 
                    response != null ? response.getCode() : "null");
                return calcularRutaFallback(longitudOrigen, latitudOrigen, 
                    longitudDestino, latitudDestino);
            }
            
            if (response.getRoutes() == null || response.getRoutes().isEmpty()) {
                log.error("OSRM no retornó rutas");
                return calcularRutaFallback(longitudOrigen, latitudOrigen, 
                    longitudDestino, latitudDestino);
            }
            
            OsrmResponseDTO.Route ruta = response.getRoutes().get(0);
            Double distanciaMetros = ruta.getDistance();
            Double duracionSegundos = ruta.getDuration();
            
            // LOG CRÍTICO: Verificar que OSRM devuelve metros y se convierten correctamente
            log.info("🔍 OSRM RAW: distanciaMetros={}, duracionSegundos={}", distanciaMetros, duracionSegundos);
            
            Double distanciaKm = distanciaMetros / 1000.0;
            Double tiempoHoras = duracionSegundos / 3600.0;
            
            //  LOG CRÍTICO: Verificar la conversión a KM
            log.info(" CONVERTIDO: distanciaKm={}, tiempoHoras={}", distanciaKm, tiempoHoras);
            
            // Calcular costo estimado usando la fórmula del TPI
            Double costoEstimado = calculoCostoService.calcularCostoAproximado(distanciaKm, null, null);
            
            log.info("Ruta calculada con OSRM: {} km, {} horas, costo ${}", 
                String.format("%.2f", distanciaKm), String.format("%.2f", tiempoHoras), String.format("%.2f", costoEstimado));
            
            return RutaCalculadaDTO.builder()
                .distanciaKm(distanciaKm)
                .tiempoHoras(tiempoHoras)
                .costoEstimado(costoEstimado)
                .origen(String.format("%.4f,%.4f", longitudOrigen, latitudOrigen))
                .destino(String.format("%.4f,%.4f", longitudDestino, latitudDestino))
                .geometry(ruta.getGeometry()) // Agregar geometría GeoJSON de OSRM
                .exito(true)
                .build();
            
        } catch (Exception e) {
            log.error("Error al llamar a OSRM: {}", e.getMessage(), e);
            return calcularRutaFallback(longitudOrigen, latitudOrigen, 
                longitudDestino, latitudDestino);
        }
    }

    /**
     * Cálculo de fallback usando fórmula de Haversine cuando OSRM no está disponible
     */
    private RutaCalculadaDTO calcularRutaFallback(
            Double longitudOrigen, Double latitudOrigen,
            Double longitudDestino, Double latitudDestino) {
        
        log.warn("Usando cálculo Haversine de fallback");
        
        Double distanciaKm = calcularDistanciaHaversine(
            latitudOrigen, longitudOrigen, latitudDestino, longitudDestino);
        
        Double tiempoHoras = estimarTiempoViaje(distanciaKm);
        
        // Calcular costo estimado usando la fórmula del TPI
        Double costoEstimado = calculoCostoService.calcularCostoAproximado(distanciaKm, null, null);
        
        return RutaCalculadaDTO.builder()
            .distanciaKm(distanciaKm)
            .tiempoHoras(tiempoHoras)
            .costoEstimado(costoEstimado)
            .origen(String.format("%.4f,%.4f", longitudOrigen, latitudOrigen))
            .destino(String.format("%.4f,%.4f", longitudDestino, latitudDestino))
            .exito(false)
            .error("OSRM no disponible, usando estimación Haversine")
            .build();
    }

    /**
     * Método legacy para compatibilidad - usa OSRM internamente
     */
    public Double calcularDistancia(Double lat1, Double lon1, Double lat2, Double lon2) {
        RutaCalculadaDTO ruta = calcularRutaReal(lon1, lat1, lon2, lat2);
        return ruta.getDistanciaKm();
    }

    /**
     * Calcula distancia usando fórmula de Haversine (fallback)
     */
    private Double calcularDistanciaHaversine(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            throw new IllegalArgumentException("Las coordenadas no pueden ser nulas");
        }

        final int R = 6371; // Radio de la Tierra en km

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        double distancia = R * c;
        
        log.info("Distancia calculada: {} km entre ({},{}) y ({},{})", 
                String.format("%.2f", distancia), lat1, lon1, lat2, lon2);
        
        return distancia;
    }

    public Double estimarTiempoViaje(Double distanciaKm) {
        if (distanciaKm == null || distanciaKm <= 0) {
            return 0.0;
        }
        
        Double tiempoHoras = distanciaKm / VELOCIDAD_PROMEDIO_KM_H;
        log.info("Tiempo estimado: {} horas para {} km", String.format("%.2f", tiempoHoras), distanciaKm);
        
        return tiempoHoras;
    }

    public Double estimarTiempoTotal(Double distanciaTotal, Integer numeroDepositos) {
        Double tiempoViaje = estimarTiempoViaje(distanciaTotal);
        
        // Añadir 2 horas por cada depósito (carga/descarga)
        Double tiempoDepositos = numeroDepositos != null ? numeroDepositos * HORAS_PARADA_DEPOSITO : 0.0;
        
        Double tiempoTotal = tiempoViaje + tiempoDepositos;
        
        log.info("Tiempo total estimado: {} horas (viaje: {}, depósitos: {})", 
                String.format("%.2f", tiempoTotal), String.format("%.2f", tiempoViaje), tiempoDepositos);
        
        return tiempoTotal;
    }

    public java.util.List<RutaCalculadaDTO> calcularRutasAlternativas(
            Double longitudOrigen, Double latitudOrigen,
            Double longitudDestino, Double latitudDestino) {
        
        java.util.List<RutaCalculadaDTO> rutasAlternativas = new java.util.ArrayList<>();
        
        try {
            log.info("Calculando rutas alternativas con OSRM: lon={}, lat={} → lon={}, lat={}", 
                longitudOrigen, latitudOrigen, longitudDestino, latitudDestino);
            
            log.info("OSRM Service URL configurada: {}", osrmServiceUrl);
            
            // Construir URL para OSRM con parámetro alternatives=true
            String coordenadas = String.format("%f,%f;%f,%f",
                longitudOrigen, latitudOrigen, longitudDestino, latitudDestino);
            
            String url = String.format("%s/route/v1/driving/%s?overview=full&geometries=geojson&alternatives=3", 
                osrmServiceUrl, coordenadas);
            
            log.info("URL completa OSRM: {}", url);
            
            // Llamar a OSRM
            @SuppressWarnings("null")
            OsrmResponseDTO response = webClientBuilder.build()
                .get()
                .uri(url)
                .retrieve()
                .bodyToMono(OsrmResponseDTO.class)
                .timeout(Duration.ofSeconds(10))
                .block();
            
            if (response == null || !"Ok".equals(response.getCode())) {
                log.warn("OSRM no retornó rutas alternativas, usando ruta principal");
                rutasAlternativas.add(calcularRutaReal(longitudOrigen, latitudOrigen, 
                    longitudDestino, latitudDestino));
                return rutasAlternativas;
            }
            
            if (response.getRoutes() == null || response.getRoutes().isEmpty()) {
                log.warn("OSRM no retornó rutas");
                rutasAlternativas.add(calcularRutaFallback(longitudOrigen, latitudOrigen, 
                    longitudDestino, latitudDestino));
                return rutasAlternativas;
            }
            
            // Procesar todas las rutas alternativas
            int contador = 1;
            for (OsrmResponseDTO.Route ruta : response.getRoutes()) {
                // OSRM devuelve distance y duration en routes[].distance Y en routes[].legs[0].distance
                // Intentar primero desde route directamente, si no desde legs
                Double distanciaMetros = ruta.getDistance();
                Double duracionSegundos = ruta.getDuration();
                
                // Si no están en el nivel de route, buscar en legs
                if ((distanciaMetros == null || distanciaMetros == 0) && 
                    ruta.getLegs() != null && !ruta.getLegs().isEmpty()) {
                    distanciaMetros = ruta.getLegs().get(0).getDistance();
                    duracionSegundos = ruta.getLegs().get(0).getDuration();
                    log.debug("Usando distance/duration desde legs: {} m, {} s", distanciaMetros, duracionSegundos);
                }
                
                // Validar que tengamos valores
                if (distanciaMetros == null || duracionSegundos == null) {
                    log.warn("Ruta {} sin datos válidos, saltando", contador);
                    contador++;
                    continue;
                }
                
                Double distanciaKm = distanciaMetros / 1000.0;
                Double tiempoHoras = duracionSegundos / 3600.0;
                
                // Calcular costo estimado usando la fórmula del TPI
                Double costoEstimado = calculoCostoService.calcularCostoAproximado(distanciaKm, null, null);
                
                log.info("Ruta alternativa {}: {} km, {} horas, costo ${}", 
                    contador, String.format("%.2f", distanciaKm), String.format("%.2f", tiempoHoras), String.format("%.2f", costoEstimado));
                
                RutaCalculadaDTO rutaDTO = RutaCalculadaDTO.builder()
                    .distanciaKm(distanciaKm)
                    .tiempoHoras(tiempoHoras)
                    .costoEstimado(costoEstimado)
                    .origen(String.format("%.4f,%.4f", longitudOrigen, latitudOrigen))
                    .destino(String.format("%.4f,%.4f", longitudDestino, latitudDestino))
                    .geometry(ruta.getGeometry()) // Agregar geometría GeoJSON
                    .exito(true)
                    .build();
                
                rutasAlternativas.add(rutaDTO);
                contador++;
            }
            
            // Si OSRM solo devuelve 1 ruta, generar alternativas simuladas
            // (rutas con pequeñas variaciones para demostrar funcionalidad)
            if (rutasAlternativas.size() == 1) {
                log.info("OSRM solo devolvió 1 ruta, generando alternativas simuladas");
                RutaCalculadaDTO rutaPrincipal = rutasAlternativas.get(0);
                
                // Alternativa 2: +8% distancia, +5% tiempo (ruta por caminos secundarios)
                Double distanciaAlt2 = rutaPrincipal.getDistanciaKm() * 1.08;
                Double costoAlt2 = calculoCostoService.calcularCostoAproximado(distanciaAlt2, null, null);
                
                RutaCalculadaDTO alternativa2 = RutaCalculadaDTO.builder()
                    .distanciaKm(distanciaAlt2)
                    .tiempoHoras(rutaPrincipal.getTiempoHoras() * 1.05)
                    .costoEstimado(costoAlt2)
                    .origen(rutaPrincipal.getOrigen())
                    .destino(rutaPrincipal.getDestino())
                    .exito(true)
                    .build();
                rutasAlternativas.add(alternativa2);
                
                // Alternativa 3: +15% distancia, +12% tiempo (ruta escénica/segura)
                Double distanciaAlt3 = rutaPrincipal.getDistanciaKm() * 1.15;
                Double costoAlt3 = calculoCostoService.calcularCostoAproximado(distanciaAlt3, null, null);
                
                RutaCalculadaDTO alternativa3 = RutaCalculadaDTO.builder()
                    .distanciaKm(distanciaAlt3)
                    .tiempoHoras(rutaPrincipal.getTiempoHoras() * 1.12)
                    .costoEstimado(costoAlt3)
                    .origen(rutaPrincipal.getOrigen())
                    .destino(rutaPrincipal.getDestino())
                    .exito(true)
                    .build();
                rutasAlternativas.add(alternativa3);
                
                log.info("Alternativas simuladas generadas: 3 rutas totales");
            }
            
            log.info("Total de rutas alternativas encontradas: {}", rutasAlternativas.size());
            
        } catch (Exception e) {
            log.error("Error al calcular rutas alternativas: {}", e.getMessage(), e);
            rutasAlternativas.add(calcularRutaFallback(longitudOrigen, latitudOrigen, 
                longitudDestino, latitudDestino));
        }
        
        return rutasAlternativas;
    }
    
    public java.util.List<ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO> generarOpcionesEstrategicas(
            Double longitudOrigen, Double latitudOrigen,
            Double longitudDestino, Double latitudDestino) {
        
        java.util.List<ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO> opciones = new java.util.ArrayList<>();
        int idOpcion = 1;
        
        // Factor de desvío máximo: 30% adicional sobre la distancia directa
        final double FACTOR_DESVIO = 1.3;
        
        try {
            log.info("=== GENERANDO OPCIONES ESTRATÉGICAS CON HEURÍSTICA ===");
            log.info("Origen: ({}, {})", latitudOrigen, longitudOrigen);
            log.info("Destino: ({}, {})", latitudDestino, longitudDestino);
            
            // --- OPCIÓN 1: RUTA DIRECTA (SIEMPRE SE CALCULA CON OSRM) ---
            // Para tener una referencia base de comparación
            log.info("Calculando opción 1: Ruta Directa (llamada OSRM real)");
            RutaCalculadaDTO rutaDirecta = calcularRutaReal(longitudOrigen, latitudOrigen, longitudDestino, latitudDestino);
            
            ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO opcionDirecta = ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO.builder()
                .idOpcion(idOpcion++)
                .descripcion("Ruta Directa (Más Rápida)")
                .etiqueta(null) // Se asignará después del ordenamiento
                .pasaPorDeposito(false)
                .nombreDeposito(null)
                .idDeposito(null)
                .cantidadTramos(1)
                .distanciaTotalKm(rutaDirecta.getDistanciaKm())
                .costoTotal(rutaDirecta.getCostoEstimado())
                .tiempoEstimadoHs(rutaDirecta.getTiempoHoras())
                .idsDepositos(new java.util.ArrayList<>())
                .nombresDepositos(new java.util.ArrayList<>())
                .build();
            
            opciones.add(opcionDirecta);
            log.info("✓ Opción 1: {} km, {} h, ${}", 
                String.format("%.2f", rutaDirecta.getDistanciaKm()),
                String.format("%.2f", rutaDirecta.getTiempoHoras()),
                String.format("%.2f", rutaDirecta.getCostoEstimado()));
            
            // --- HEURÍSTICA PARA FILTRAR DEPÓSITOS CANDIDATOS ---
            // Calcular distancia lineal directa (Haversine) - RÁPIDO, matemática pura
            double distanciaDirectaLineal = calcularDistanciaHaversine(
                latitudOrigen, longitudOrigen, latitudDestino, longitudDestino);
            
            log.info("Distancia lineal directa: {} km", String.format("%.2f", distanciaDirectaLineal));
            log.info("Factor de desvío máximo permitido: {}% ({}x)", (FACTOR_DESVIO - 1) * 100, FACTOR_DESVIO);
            
            java.util.List<ar.edu.utn.frc.logistica.entities.Deposito> todosDepositos = depositoRepository.findAll();
            log.info("Evaluando {} depósitos con heurística de Elipse de Eficiencia...", todosDepositos.size());
            
            int depositosDescartados = 0;
            int depositosCandidatos = 0;
            
            for (ar.edu.utn.frc.logistica.entities.Deposito deposito : todosDepositos) {
                try {
                    Double latDeposito = Double.parseDouble(deposito.getLatitud());
                    Double lonDeposito = deposito.getLongitud();
                    
                    // FILTRO HEURÍSTICO: Calcular distancias lineales (Haversine) - MUY RÁPIDO
                    double distOrigenDeposito = calcularDistanciaHaversine(
                        latitudOrigen, longitudOrigen, latDeposito, lonDeposito);
                    double distDepositoDestino = calcularDistanciaHaversine(
                        latDeposito, lonDeposito, latitudDestino, longitudDestino);
                    
                    double distanciaConDesvio = distOrigenDeposito + distDepositoDestino;
                    double desvioPermitido = distanciaDirectaLineal * FACTOR_DESVIO;
                    
                    // ¿El depósito está dentro de la "elipse de eficiencia"?
                    if (distanciaConDesvio <= desvioPermitido) {
                        // ✓ CANDIDATO VIABLE - Ahora SÍ llamamos a OSRM (costoso pero justificado)
                        depositosCandidatos++;
                        log.info("  ✓ {} es candidato viable (desvío: {} km vs máx: {} km)", 
                            deposito.getNombre(),
                            String.format("%.2f", distanciaConDesvio),
                            String.format("%.2f", desvioPermitido));
                        
                        // Tramo 1: Origen → Depósito (OSRM real)
                        RutaCalculadaDTO tramo1 = calcularRutaReal(longitudOrigen, latitudOrigen, lonDeposito, latDeposito);
                        
                        // Tramo 2: Depósito → Destino (OSRM real)
                        RutaCalculadaDTO tramo2 = calcularRutaReal(lonDeposito, latDeposito, longitudDestino, latitudDestino);
                        
                        // Sumar totales REALES de OSRM
                        Double distanciaTotal = tramo1.getDistanciaKm() + tramo2.getDistanciaKm();
                        Double tiempoTotal = tramo1.getTiempoHoras() + tramo2.getTiempoHoras() + HORAS_PARADA_DEPOSITO;
                        
                        // Calcular costo total con estadía en depósito
                        Double costoRuta = calculoCostoService.calcularCostoAproximado(distanciaTotal, null, null);
                        Double costoEstadia = deposito.getCostoEstadiaDiario() * (HORAS_PARADA_DEPOSITO / 24.0);
                        Double costoTotal = costoRuta + costoEstadia;
                        
                        ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO opcionDeposito = ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO.builder()
                            .idOpcion(idOpcion++)
                            .descripcion(String.format("Vía %s (Consolidación)", deposito.getNombre()))
                            .etiqueta(null) // Se asignará después del ordenamiento
                            .pasaPorDeposito(true)
                            .nombreDeposito(deposito.getNombre())
                            .idDeposito(deposito.getId())
                            .cantidadTramos(2)
                            .distanciaTotalKm(distanciaTotal)
                            .costoTotal(costoTotal)
                            .tiempoEstimadoHs(tiempoTotal)
                            .idsDepositos(java.util.List.of(deposito.getId()))
                            .nombresDepositos(java.util.List.of(deposito.getNombre()))
                            .build();
                        
                        opciones.add(opcionDeposito);
                        log.info("    ✓ Opción {}: {} km (real OSRM), {} h, ${}", 
                            opcionDeposito.getIdOpcion(),
                            String.format("%.2f", distanciaTotal),
                            String.format("%.2f", tiempoTotal),
                            String.format("%.2f", costoTotal));
                        
                    } else {
                        // ✗ DESCARTADO - No vale la pena calcular con OSRM
                        depositosDescartados++;
                        log.debug("  ✗ {} descartado por heurística (desvío {} km > máx {} km)", 
                            deposito.getNombre(),
                            String.format("%.2f", distanciaConDesvio),
                            String.format("%.2f", desvioPermitido));
                    }
                    
                } catch (Exception e) {
                    log.warn("Error al evaluar depósito {}: {}", deposito.getNombre(), e.getMessage());
                    depositosDescartados++;
                }
            }
            
            log.info("=== RESULTADO HEURÍSTICA ===");
            log.info("Depósitos candidatos (OSRM calculado): {}", depositosCandidatos);
            log.info("Depósitos descartados (sin cálculo OSRM): {}", depositosDescartados);
            log.info("Ahorro estimado: evitamos {} llamadas costosas a OSRM", depositosDescartados * 2);
            
            // --- GENERAR OPCIÓN CON DOS DEPÓSITOS (LA MÁS LARGA) ---
            if (depositosCandidatos >= 2) {
                try {
                    log.info("=== GENERANDO OPCIÓN CON DOS DEPÓSITOS ===");
                    
                    // Buscar los dos depósitos más alejados entre los candidatos
                    java.util.List<ar.edu.utn.frc.logistica.entities.Deposito> depositosViables = todosDepositos.stream()
                        .filter(d -> opciones.stream()
                            .anyMatch(o -> o.getIdDeposito() != null && o.getIdDeposito().equals(d.getId())))
                        .collect(java.util.stream.Collectors.toList());
                    
                    if (depositosViables.size() >= 2) {
                        // Encontrar el par de depósitos que maximice la distancia total
                        ar.edu.utn.frc.logistica.entities.Deposito deposito1 = null;
                        ar.edu.utn.frc.logistica.entities.Deposito deposito2 = null;
                        double maxDistancia = 0;
                        
                        for (int i = 0; i < depositosViables.size() - 1; i++) {
                            for (int j = i + 1; j < depositosViables.size(); j++) {
                                ar.edu.utn.frc.logistica.entities.Deposito d1 = depositosViables.get(i);
                                ar.edu.utn.frc.logistica.entities.Deposito d2 = depositosViables.get(j);
                                
                                double lat1 = Double.parseDouble(d1.getLatitud());
                                double lon1 = d1.getLongitud();
                                double lat2 = Double.parseDouble(d2.getLatitud());
                                double lon2 = d2.getLongitud();
                                
                                double distancia = calcularDistanciaHaversine(lat1, lon1, lat2, lon2);
                                
                                if (distancia > maxDistancia) {
                                    maxDistancia = distancia;
                                    deposito1 = d1;
                                    deposito2 = d2;
                                }
                            }
                        }
                        
                        if (deposito1 != null && deposito2 != null) {
                            // Determinar orden óptimo (cuál va primero según cercanía al origen)
                            double latDep1 = Double.parseDouble(deposito1.getLatitud());
                            double lonDep1 = deposito1.getLongitud();
                            double latDep2 = Double.parseDouble(deposito2.getLatitud());
                            double lonDep2 = deposito2.getLongitud();
                            
                            // Convertir coordenadas de origen a primitivos
                            double latOrigen = latitudOrigen.doubleValue();
                            double lonOrigen = longitudOrigen.doubleValue();
                            
                            double distOrigenD1 = calcularDistanciaHaversine(latOrigen, lonOrigen, latDep1, lonDep1);
                            double distOrigenD2 = calcularDistanciaHaversine(latOrigen, lonOrigen, latDep2, lonDep2);
                            
                            // Intercambiar si d2 está más cerca del origen
                            if (distOrigenD2 < distOrigenD1) {
                                ar.edu.utn.frc.logistica.entities.Deposito temp = deposito1;
                                deposito1 = deposito2;
                                deposito2 = temp;
                            }
                            
                            Double latDeposito1 = Double.parseDouble(deposito1.getLatitud());
                            Double lonDeposito1 = deposito1.getLongitud();
                            Double latDeposito2 = Double.parseDouble(deposito2.getLatitud());
                            Double lonDeposito2 = deposito2.getLongitud();
                            
                            // Calcular 3 tramos con OSRM
                            RutaCalculadaDTO tramo1 = calcularRutaReal(longitudOrigen, latitudOrigen, lonDeposito1, latDeposito1);
                            RutaCalculadaDTO tramo2 = calcularRutaReal(lonDeposito1, latDeposito1, lonDeposito2, latDeposito2);
                            RutaCalculadaDTO tramo3 = calcularRutaReal(lonDeposito2, latDeposito2, longitudDestino, latitudDestino);
                            
                            Double distanciaTotal = tramo1.getDistanciaKm() + tramo2.getDistanciaKm() + tramo3.getDistanciaKm();
                            Double tiempoTotal = tramo1.getTiempoHoras() + tramo2.getTiempoHoras() + tramo3.getTiempoHoras() + (HORAS_PARADA_DEPOSITO * 2);
                            
                            Double costoRuta = calculoCostoService.calcularCostoAproximado(distanciaTotal, null, null);
                            Double costoEstadia1 = deposito1.getCostoEstadiaDiario() * (HORAS_PARADA_DEPOSITO / 24.0);
                            Double costoEstadia2 = deposito2.getCostoEstadiaDiario() * (HORAS_PARADA_DEPOSITO / 24.0);
                            Double costoTotal = costoRuta + costoEstadia1 + costoEstadia2;
                            
                            ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO opcionDosDepositos = ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO.builder()
                                .idOpcion(idOpcion++)
                                .descripcion(String.format("Vía %s y %s (Multi-Consolidación)", deposito1.getNombre(), deposito2.getNombre()))
                                .etiqueta("La Más Larga")
                                .pasaPorDeposito(true)
                                .nombreDeposito(String.format("%s → %s", deposito1.getNombre(), deposito2.getNombre()))
                                .idDeposito(deposito1.getId()) // Primer depósito como referencia
                                .cantidadTramos(3)
                                .distanciaTotalKm(distanciaTotal)
                                .costoTotal(costoTotal)
                                .tiempoEstimadoHs(tiempoTotal)
                                .idsDepositos(java.util.List.of(deposito1.getId(), deposito2.getId()))
                                .nombresDepositos(java.util.List.of(deposito1.getNombre(), deposito2.getNombre()))
                                .build();
                            
                            opciones.add(opcionDosDepositos);
                            log.info("✓ Opción con 2 depósitos: {} → {} → Destino ({} km, {} h, ${})",
                                deposito1.getNombre(), deposito2.getNombre(),
                                String.format("%.2f", distanciaTotal),
                                String.format("%.2f", tiempoTotal),
                                String.format("%.2f", costoTotal));
                        }
                    }
                } catch (Exception e) {
                    log.warn("No se pudo generar opción con dos depósitos: {}", e.getMessage());
                }
            }
            
            // Ordenar por costo (más barata primero)
            opciones.sort((o1, o2) -> Double.compare(o1.getCostoTotal(), o2.getCostoTotal()));
            
            // --- ETIQUETAR OPCIONES ---
            if (!opciones.isEmpty()) {
                // La primera (después de ordenar por costo) es la más barata
                opciones.get(0).setEtiqueta("Mejor Precio");
                
                // Buscar la más rápida (menor tiempo)
                ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO masRapida = opciones.stream()
                    .min(java.util.Comparator.comparing(ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO::getTiempoEstimadoHs))
                    .orElse(null);
                
                if (masRapida != null) {
                    // Si la más rápida es también la más barata, combinar etiquetas
                    if (masRapida.equals(opciones.get(0))) {
                        masRapida.setEtiqueta("Mejor Precio + Más Rápida ");
                    } else {
                        masRapida.setEtiqueta("Más Rápida");
                    }
                }
                
                log.info("✓ Etiquetas asignadas: Mejor Precio → Opción {}, Más Rápida → Opción {}", 
                    opciones.get(0).getIdOpcion(),
                    masRapida != null ? masRapida.getIdOpcion() : "N/A");
            }
            
            log.info("Total de opciones estratégicas generadas: {}", opciones.size());
            
        } catch (Exception e) {
            log.error("Error al generar opciones estratégicas: {}", e.getMessage(), e);
            // Devolver al menos la ruta directa como fallback
            if (opciones.isEmpty()) {
                try {
                    RutaCalculadaDTO rutaFallback = calcularRutaFallback(longitudOrigen, latitudOrigen, longitudDestino, latitudDestino);
                    opciones.add(ar.edu.utn.frc.logistica.dtos.OpcionRutaDTO.builder()
                        .idOpcion(1)
                        .descripcion("Ruta Directa (Estimación)")
                        .etiqueta("Única Disponible")
                        .pasaPorDeposito(false)
                        .cantidadTramos(1)
                        .distanciaTotalKm(rutaFallback.getDistanciaKm())
                        .costoTotal(rutaFallback.getCostoEstimado())
                        .tiempoEstimadoHs(rutaFallback.getTiempoHoras())
                        .idsDepositos(new java.util.ArrayList<>())
                        .nombresDepositos(new java.util.ArrayList<>())
                        .build());
                } catch (Exception ex) {
                    log.error("Error crítico en fallback: {}", ex.getMessage());
                }
            }
        }
        
        return opciones;
    }
    
    /**
     * Calcula el tiempo real transcurrido entre dos fechas en formato String
     * @param fechaInicio Fecha/hora de inicio en formato "yyyy-MM-dd HH:mm:ss"
     * @param fechaFin Fecha/hora de fin en formato "yyyy-MM-dd HH:mm:ss"
     * @return Tiempo transcurrido en horas
     */
    public Double calcularTiempoReal(String fechaInicio, String fechaFin) {
        try {
            java.time.format.DateTimeFormatter formatter = 
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            
            java.time.LocalDateTime inicio = java.time.LocalDateTime.parse(fechaInicio, formatter);
            java.time.LocalDateTime fin = java.time.LocalDateTime.parse(fechaFin, formatter);
            
            java.time.Duration duracion = java.time.Duration.between(inicio, fin);
            
            // Usar toSeconds() para mayor precisión (no trunca como toMinutes())
            double segundos = duracion.toSeconds();
            double horas = segundos / 3600.0;
            
            log.debug("Tiempo calculado: {} segundos = {} horas (desde {} hasta {})", 
                segundos, String.format("%.4f", horas), fechaInicio, fechaFin);
            
            return horas;
            
        } catch (Exception e) {
            log.error("Error al calcular tiempo real: {}", e.getMessage(), e);
            return 0.0;
        }
    }
    
    /**
     * DTO interno para representar un leg (segmento) de una ruta multi-waypoint
     */
    public static class LegData {
        private final Double distanciaMetros;
        private final Double duracionSegundos;
        
        public LegData(Double distanciaMetros, Double duracionSegundos) {
            this.distanciaMetros = distanciaMetros;
            this.duracionSegundos = duracionSegundos;
        }
        
        public Double getDistanciaMetros() {
            return distanciaMetros;
        }
        
        public Double getDuracionSegundos() {
            return duracionSegundos;
        }
    }
    
    /**
     * Calcula una ruta con múltiples waypoints (origen + depósitos + destino)
     * Llama a OSRM con coordenadas separadas por punto y coma
     * 
     * @param coordenadas Lista de coordenadas en formato "longitud,latitud"
     * @return Lista de legs (segmentos) con distancia y duración
     */
    public java.util.List<LegData> calcularRutaConWaypoints(java.util.List<String> coordenadas) {
        try {
            log.info("Calculando ruta con {} waypoints usando OSRM", coordenadas.size());
            
            // Construir URL para OSRM con waypoints separados por ;
            String waypointsStr = String.join(";", coordenadas);
            String url = String.format("%s/route/v1/driving/%s?overview=full&geometries=geojson", 
                osrmServiceUrl, waypointsStr);
            
            log.debug("URL OSRM multi-waypoint: {}", url);
            
            // Llamar a OSRM
            @SuppressWarnings("null")
            OsrmResponseDTO response = webClientBuilder.build()
                .get()
                .uri(url)
                .retrieve()
                .bodyToMono(OsrmResponseDTO.class)
                .timeout(Duration.ofSeconds(15))
                .block();
            
            if (response == null || !"Ok".equals(response.getCode())) {
                log.error("OSRM retornó error: {}", response != null ? response.getCode() : "null");
                throw new RuntimeException("Error al calcular ruta con OSRM");
            }
            
            if (response.getRoutes() == null || response.getRoutes().isEmpty()) {
                log.error("OSRM no retornó rutas");
                throw new RuntimeException("OSRM no retornó rutas");
            }
            
            OsrmResponseDTO.Route ruta = response.getRoutes().get(0);
            
            if (ruta.getLegs() == null || ruta.getLegs().isEmpty()) {
                log.error("OSRM no retornó legs");
                throw new RuntimeException("OSRM no retornó legs para la ruta");
            }
            
            log.info("OSRM retornó {} legs", ruta.getLegs().size());
            
            // Convertir legs de OSRM a nuestra estructura LegData
            java.util.List<LegData> legs = new java.util.ArrayList<>();
            for (OsrmResponseDTO.Leg leg : ruta.getLegs()) {
                legs.add(new LegData(leg.getDistance(), leg.getDuration()));
                log.debug("Leg: {} m, {} s", leg.getDistance(), leg.getDuration());
            }
            
            return legs;
            
        } catch (Exception e) {
            log.error("Error al calcular ruta con waypoints: {}", e.getMessage(), e);
            throw new RuntimeException("Error al calcular ruta con waypoints: " + e.getMessage());
        }
    }
    
    /**
     * Calcula rutas alternativas con depósitos intermedios
     * 
     * @param lonOrigen Longitud origen
     * @param latOrigen Latitud origen
     * @param lonDestino Longitud destino
     * @param latDestino Latitud destino
     * @param depositosIds Lista de IDs de depósitos intermedios
     * @return Lista con una ruta calculada (multi-tramo)
     */
    public java.util.List<RutaCalculadaDTO> calcularRutasConDepositos(
            Double lonOrigen, Double latOrigen,
            Double lonDestino, Double latDestino,
            java.util.List<Long> depositosIds) {
        
        try {
            log.info("Calculando ruta con {} depósitos usando OSRM", depositosIds.size());
            
            // Construir lista de coordenadas: origen + depósitos + destino
            java.util.List<String> coordenadas = new java.util.ArrayList<>();
            coordenadas.add(String.format("%f,%f", lonOrigen, latOrigen));
            
            // Buscar depósitos y agregar coordenadas
            for (Long depositoId : depositosIds) {
                ar.edu.utn.frc.logistica.entities.Deposito deposito = 
                    depositoRepository.findById(depositoId)
                        .orElseThrow(() -> new RuntimeException("Depósito no encontrado: " + depositoId));
                coordenadas.add(String.format("%f,%f", 
                    deposito.getLongitud(), 
                    Double.parseDouble(deposito.getLatitud())));
            }
            
            coordenadas.add(String.format("%f,%f", lonDestino, latDestino));
            
            log.info("Coordenadas para OSRM: {}", coordenadas);
            
            // Llamar a OSRM con waypoints
            java.util.List<LegData> legs = calcularRutaConWaypoints(coordenadas);
            
            // Calcular totales sumando todos los legs
            double distanciaTotal = 0;
            double duracionTotal = 0;
            
            for (LegData leg : legs) {
                distanciaTotal += leg.getDistanciaMetros();
                duracionTotal += leg.getDuracionSegundos();
            }
            
            double distanciaKm = distanciaTotal / 1000.0;
            double tiempoHoras = duracionTotal / 3600.0;
            
            // Calcular costo total usando el servicio de costos
            Double costoEstimado = calculoCostoService.calcularCostoAproximado(distanciaKm, null, null);
            
            // Crear DTO de ruta calculada
            RutaCalculadaDTO ruta = RutaCalculadaDTO.builder()
                .distanciaKm(distanciaKm)
                .tiempoHoras(tiempoHoras)
                .costoEstimado(costoEstimado)
                .build();
            
            log.info("Ruta con depósitos calculada: {} km, {} h, ${}", 
                String.format("%.2f", distanciaKm),
                String.format("%.2f", tiempoHoras),
                String.format("%.2f", costoEstimado));
            
            // Devolver lista con una sola ruta (la calculada)
            java.util.List<RutaCalculadaDTO> rutas = new java.util.ArrayList<>();
            rutas.add(ruta);
            
            return rutas;
            
        } catch (Exception e) {
            log.error("Error al calcular ruta con depósitos: {}", e.getMessage(), e);
            throw new RuntimeException("Error al calcular ruta con depósitos: " + e.getMessage());
        }
    }
    
    private double calcularDistanciaHaversine(double lat1, double lon1, double lat2, double lon2) {
        final int RADIO_TIERRA_KM = 6371; // Radio medio de la Tierra en kilómetros
        
        // Convertir grados a radianes
        double latDistancia = Math.toRadians(lat2 - lat1);
        double lonDistancia = Math.toRadians(lon2 - lon1);
        
        // Fórmula de Haversine
        double a = Math.sin(latDistancia / 2) * Math.sin(latDistancia / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistancia / 2) * Math.sin(lonDistancia / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        // Distancia final en kilómetros
        return RADIO_TIERRA_KM * c;
    }
}
