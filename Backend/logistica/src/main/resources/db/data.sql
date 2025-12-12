-- Insertar datos de ejemplo en Deposito
INSERT INTO public.Deposito (nombre, latitud, longitud, costoEstadiaDiario, direccion) VALUES
('Deposito Central CABA', '-34.6037', '-58.3816', 100, 'Av. Rivadavia 1500, CABA'),
('Deposito Norte GBA', '-34.425', '-58.574', 80, 'Ruta 9 Km 25, San Isidro'),
('Deposito Oeste GBA', '-34.670', '-58.737', 75, 'Ruta 5 Km 30, La Matanza'),
('Deposito Sur CABA', '-34.7500', '-58.4000', 95, 'Av. Donato Álvarez 2000, CABA');

-- Insertar datos de ejemplo en Camion
INSERT INTO public.Camion (dominio, nombre_transportista, telefono, capacidad_peso, capacidad_volumen, disponibilidad, consumo_combustible, costo_km) VALUES
('ABC123', 'Juan Perez', '1123456789', 1000, 50, true, 0.5, 100),
('DEF456', 'Carlos Lopez', '1134567890', 1500, 75, true, 0.6, 150),
('GHI789', 'Maria Garcia', '1145678901', 2000, 100, true, 0.7, 200),
('JKL012', 'Pedro Martinez', '1156789012', 800, 40, true, 0.4, 80);

-- Insertar datos de ejemplo en Tarifa
INSERT INTO public.Tarifa (cargoGestionPorTramo, costoKmBase, valorLitroCombustible, fechaVigenciaDesde, fechaVigenciaHasta) VALUES
(50.0, 25.0, 200.0, '2025-01-01', '2025-12-31'),
(75.0, 35.0, 210.0, '2025-02-01', '2025-12-31'),
(100.0, 45.0, 220.0, '2025-03-01', '2025-12-31');

-- Insertar datos de ejemplo en Ruta
INSERT INTO public.ruta (cantidad_depositos, cantidad_tramos, fecha_creacion, fecha_actualizacion) VALUES
(2, 3, '2025-01-15', '2025-01-15'),
(3, 5, '2025-02-10', '2025-02-10'),
(2, 2, '2025-03-05', '2025-03-05');

-- Insertar datos de ejemplo en Tramo
INSERT INTO public.tramo (id_ruta, tipo, estado, origen_lat, origen_long, destino_lat, destino_long, costo_aproximado, costo_real, fecha_hora_inicio, fecha_hora_fin, id_camion, id_deposito_origen, id_deposito_destino) VALUES
(1, 'TERRESTRE', 'PENDIENTE', '-34.6037', '-58.3816', '-34.425', '-58.574', 250.0, NULL, NULL, NULL, 1, 1, 2),
(1, 'TERRESTRE', 'PENDIENTE', '-34.425', '-58.574', '-34.670', '-58.737', 300.0, NULL, NULL, NULL, 2, 2, 3),
(1, 'TERRESTRE', 'PENDIENTE', '-34.670', '-58.737', '-34.6037', '-58.3816', 280.0, NULL, NULL, NULL, 3, 3, 1),
(2, 'TERRESTRE', 'PENDIENTE', '-34.6037', '-58.3816', '-34.425', '-58.574', 250.0, NULL, NULL, NULL, 1, 1, 2),
(2, 'TERRESTRE', 'PENDIENTE', '-34.425', '-58.574', '-34.750', '-58.400', 320.0, NULL, NULL, NULL, 4, 2, 4),
(3, 'TERRESTRE', 'PENDIENTE', '-34.6037', '-58.3816', '-34.670', '-58.737', 500.0, NULL, NULL, NULL, 2, 1, 3);
