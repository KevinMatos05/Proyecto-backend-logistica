#!/bin/bash

# Script de inicialización automática de OSRM
# Solo procesa los datos si no existen los archivos .osrm

DATA_DIR="/data"
MAP_FILE="argentina-latest.osrm"

if [ ! -f "$DATA_DIR/$MAP_FILE" ]; then
    echo "⏳ Procesando datos de OSRM (esto puede tardar varios minutos)..."
    
    # Descargar si no existe el .pbf
    if [ ! -f "$DATA_DIR/argentina-latest.osm.pbf" ]; then
        echo "📥 Descargando mapa de Argentina..."
        wget -O "$DATA_DIR/argentina-latest.osm.pbf" \
            "https://download.geofabrik.de/south-america/argentina-latest.osm.pbf"
    fi
    
    # Procesar con OSRM
    echo "🔧 Extrayendo datos..."
    osrm-extract -p /opt/car.lua "$DATA_DIR/argentina-latest.osm.pbf" || exit 1
    
    echo "📊 Particionando datos..."
    osrm-partition "$DATA_DIR/$MAP_FILE" || exit 1
    
    echo "⚡ Personalizando datos..."
    osrm-customize "$DATA_DIR/$MAP_FILE" || exit 1
    
    echo "✅ Procesamiento completado!"
else
    echo "✅ Datos OSRM ya procesados, iniciando servicio..."
fi

# Iniciar el servicio OSRM
exec osrm-routed --algorithm mld "$DATA_DIR/$MAP_FILE"
