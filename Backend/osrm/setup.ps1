# Script para configurar OSRM con datos de Argentina
# Ejecutar desde la carpeta osrm: .\setup.ps1
# O desde la raíz del proyecto: .\osrm\setup.ps1

Write-Host "🧭 Configurando OSRM para TPI Backend de Aplicaciones" -ForegroundColor Cyan
Write-Host ""

# Determinar directorio de trabajo (raíz del proyecto)
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$projectRoot = Split-Path -Parent $scriptDir
Set-Location $projectRoot

Write-Host "📂 Directorio del proyecto: $projectRoot" -ForegroundColor Cyan
Write-Host ""

# Verificar Docker
Write-Host "📦 Verificando Docker..." -ForegroundColor Yellow
try {
    $dockerVersion = docker --version
    Write-Host "✅ Docker encontrado: $dockerVersion" -ForegroundColor Green
} catch {
    Write-Host "❌ Docker no está instalado o no está en el PATH" -ForegroundColor Red
    Write-Host "Por favor instala Docker Desktop desde: https://www.docker.com/products/docker-desktop" -ForegroundColor Yellow
    exit 1
}

# Crear directorio osrm-data
Write-Host ""
Write-Host "📁 Creando directorio osrm-data..." -ForegroundColor Yellow
if (!(Test-Path "osrm-data")) {
    New-Item -ItemType Directory -Path "osrm-data" | Out-Null
    Write-Host "✅ Directorio creado" -ForegroundColor Green
} else {
    Write-Host "ℹ️  Directorio ya existe" -ForegroundColor Cyan
}

# Descargar mapa de Argentina
$archivoMapa = "osrm-data\argentina-latest.osm.pbf"
if (!(Test-Path $archivoMapa)) {
    Write-Host ""
    Write-Host "🗺️  Descargando mapa de Argentina (383 MB)..." -ForegroundColor Yellow
    Write-Host "Esto puede tardar varios minutos dependiendo de tu conexión..." -ForegroundColor Cyan
    
    try {
        Invoke-WebRequest -Uri "https://download.geofabrik.de/south-america/argentina-latest.osm.pbf" `
                          -OutFile $archivoMapa `
                          -UseBasicParsing
        Write-Host "✅ Mapa descargado exitosamente" -ForegroundColor Green
    } catch {
        Write-Host "❌ Error al descargar el mapa: $_" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "ℹ️  Mapa ya descargado" -ForegroundColor Cyan
}

# Procesar datos - osrm-extract
$archivoOsrm = "osrm-data\argentina-latest.osrm"
if (!(Test-Path $archivoOsrm)) {
    Write-Host ""
    Write-Host "⚙️  Procesando datos con osrm-extract..." -ForegroundColor Yellow
    Write-Host "Esto puede tardar 5-10 minutos..." -ForegroundColor Cyan
    
    try {
        docker run --rm -t `
            -v "${PWD}\osrm-data:/data" `
            osrm/osrm-backend `
            osrm-extract -p /opt/car.lua /data/argentina-latest.osm.pbf
        
        Write-Host "✅ osrm-extract completado" -ForegroundColor Green
    } catch {
        Write-Host "❌ Error en osrm-extract: $_" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "ℹ️  Datos ya extraídos" -ForegroundColor Cyan
}

# Generar jerarquía - osrm-contract
$archivoContract = "osrm-data\argentina-latest.osrm.hsgr"
if (!(Test-Path $archivoContract)) {
    Write-Host ""
    Write-Host "⚙️  Generando jerarquía con osrm-contract..." -ForegroundColor Yellow
    Write-Host "Esto puede tardar 10-15 minutos..." -ForegroundColor Cyan
    
    try {
        docker run --rm -t `
            -v "${PWD}\osrm-data:/data" `
            osrm/osrm-backend `
            osrm-contract /data/argentina-latest.osrm
        
        Write-Host "✅ osrm-contract completado" -ForegroundColor Green
    } catch {
        Write-Host "❌ Error en osrm-contract: $_" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "ℹ️  Jerarquía ya generada" -ForegroundColor Cyan
}

# Levantar servicio OSRM
Write-Host ""
Write-Host "🚀 Levantando servicio OSRM..." -ForegroundColor Yellow
try {
    docker compose -f osrm\docker-compose.yml up -d
    Write-Host "✅ Servicio OSRM iniciado" -ForegroundColor Green
} catch {
    Write-Host "❌ Error al levantar el servicio: $_" -ForegroundColor Red
    exit 1
}

# Esperar a que el servicio esté listo
Write-Host ""
Write-Host "⏳ Esperando a que OSRM esté listo..." -ForegroundColor Yellow
Start-Sleep -Seconds 3

# Probar el servicio
Write-Host ""
Write-Host "Probando servicio OSRM (Cordoba -> Rosario)..." -ForegroundColor Yellow
try {
    $testUrl = "http://localhost:5000/route/v1/driving/-64.18105,-31.4135;-60.69850,-32.9471?overview=false"
    $response = Invoke-RestMethod -Uri $testUrl
    
    if ($response.code -eq "Ok") {
        $distanciaKm = [math]::Round($response.routes[0].distance / 1000, 2)
        $tiempoHoras = [math]::Round($response.routes[0].duration / 3600, 2)
        
        Write-Host "OSRM funcionando correctamente" -ForegroundColor Green
        Write-Host "   Distancia: $distanciaKm km" -ForegroundColor Cyan
        Write-Host "   Tiempo: $tiempoHoras horas" -ForegroundColor Cyan
    } else {
        Write-Host "OSRM respondio con codigo: $($response.code)" -ForegroundColor Yellow
    }
} catch {
    Write-Host "No se pudo conectar a OSRM, pero el servicio esta corriendo" -ForegroundColor Yellow
    Write-Host "   Intenta nuevamente en unos segundos" -ForegroundColor Cyan
}

Write-Host ""
Write-Host "═══════════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "🎉 Configuración completada!" -ForegroundColor Green
Write-Host ""
Write-Host "📡 Servicio OSRM disponible en: http://localhost:5000" -ForegroundColor Cyan
Write-Host ""
Write-Host "🧪 Prueba el servicio:" -ForegroundColor Yellow
Write-Host "   Swagger UI: http://localhost:8081/swagger-ui.html" -ForegroundColor White
Write-Host "   Endpoint: GET /api/rutas/test/cordoba-rosario" -ForegroundColor White
Write-Host ""
Write-Host "🛑 Para detener OSRM:" -ForegroundColor Yellow
Write-Host "   docker compose -f osrm\docker-compose.yml down" -ForegroundColor White
Write-Host "═══════════════════════════════════════════════════" -ForegroundColor Cyan
