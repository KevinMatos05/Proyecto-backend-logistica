-- Script para poblar ciudades principales de Argentina
-- Ejecutar este script después de crear la base de datos de logística

INSERT INTO ciudad (nombre, provincia, latitud, longitud, descripcion) VALUES
('Buenos Aires', 'Buenos Aires', -34.6037, -58.3816, 'Capital Federal de Argentina'),
('Córdoba', 'Córdoba', -31.4135, -64.1810, 'Capital de la provincia de Córdoba'),
('Rosario', 'Santa Fe', -32.9468, -60.6393, 'Ciudad más importante de Santa Fe'),
('Mendoza', 'Mendoza', -32.8895, -68.8458, 'Capital de Mendoza'),
('La Plata', 'Buenos Aires', -34.9215, -57.9545, 'Capital de la provincia de Buenos Aires'),
('San Miguel de Tucumán', 'Tucumán', -26.8241, -65.2226, 'Capital de Tucumán'),
('Mar del Plata', 'Buenos Aires', -38.0055, -57.5426, 'Ciudad costera de Buenos Aires'),
('Salta', 'Salta', -24.7821, -65.4232, 'Capital de la provincia de Salta'),
('Santa Fe', 'Santa Fe', -31.6107, -60.6973, 'Capital de la provincia de Santa Fe'),
('San Juan', 'San Juan', -31.5375, -68.5364, 'Capital de San Juan'),
('Resistencia', 'Chaco', -27.4514, -58.9867, 'Capital del Chaco'),
('Paraná', 'Entre Ríos', -31.7333, -60.5293, 'Capital de Entre Ríos'),
('Posadas', 'Misiones', -27.3671, -55.8961, 'Capital de Misiones'),
('Neuquén', 'Neuquén', -38.9516, -68.0591, 'Capital de Neuquén'),
('Santiago del Estero', 'Santiago del Estero', -27.7951, -64.2615, 'Capital de Santiago del Estero'),
('Corrientes', 'Corrientes', -27.4692, -58.8306, 'Capital de Corrientes'),
('San Salvador de Jujuy', 'Jujuy', -24.1858, -65.2995, 'Capital de Jujuy'),
('Bahía Blanca', 'Buenos Aires', -38.7183, -62.2663, 'Puerto importante de Buenos Aires'),
('Formosa', 'Formosa', -26.1775, -58.1781, 'Capital de Formosa'),
('San Luis', 'San Luis', -33.3017, -66.3378, 'Capital de San Luis'),
('Catamarca', 'Catamarca', -28.4696, -65.7795, 'Capital de Catamarca'),
('La Rioja', 'La Rioja', -29.4131, -66.8558, 'Capital de La Rioja'),
('Río Cuarto', 'Córdoba', -33.1234, -64.3494, 'Ciudad importante de Córdoba'),
('Comodoro Rivadavia', 'Chubut', -45.8642, -67.4822, 'Ciudad petrolera de Chubut'),
('San Carlos de Bariloche', 'Río Negro', -41.1335, -71.3103, 'Centro turístico de Río Negro'),
('Ushuaia', 'Tierra del Fuego', -54.8019, -68.3030, 'Ciudad más austral del mundo'),
('Río Gallegos', 'Santa Cruz', -51.6226, -69.2181, 'Capital de Santa Cruz'),
('Rawson', 'Chubut', -43.3002, -65.1023, 'Capital de Chubut'),
('Viedma', 'Río Negro', -40.8135, -62.9967, 'Capital de Río Negro');

-- Verificar inserción
SELECT COUNT(*) as total_ciudades FROM ciudad;
