-- Script para poblar depósitos principales de Argentina
-- Ejecutar este script después de crear la base de datos de logística

INSERT INTO deposito (nombre, direccion, latitud, longitud, costoestadiadiario) VALUES
('Deposito Central CABA', 'Av. Warnes 2500, Buenos Aires', '-34.599722', -58.465278, 5000.00),
('Deposito Zona Norte', 'Panamericana Km 35, San Fernando', '-34.441667', -58.558611, 4500.00),
('Deposito Zona Sur', 'Camino Gral Belgrano 3500, La Plata', '-34.938333', -57.941111, 4200.00),
('Deposito Córdoba Capital', 'Av. Circunvalación Km 8, Córdoba', '-31.391389', -64.183889, 4800.00),
('Deposito Rosario', 'Av. Circunvalación 25 de Mayo Km 4, Rosario', '-32.965278', -60.665833, 4600.00),
('Deposito Mendoza', 'Ruta 40 Km 10, Guaymallén, Mendoza', '-32.903889', -68.798056, 4400.00),
('Deposito Tucumán', 'Av. Mate de Luna 3000, San Miguel de Tucumán', '-26.819444', -65.219167, 4000.00),
('Deposito Salta', 'Ruta 51 Km 5, Cerrillos, Salta', '-24.898333', -65.487500, 3800.00),
('Deposito Santa Fe', 'Ruta 168 Km 12, Sauce Viejo, Santa Fe', '-31.695556', -60.821111, 3900.00),
('Deposito Mar del Plata', 'Ruta 2 Km 398, Mar del Plata', '-37.976111', -57.594722, 4300.00);

-- Verificar datos cargados
SELECT COUNT(*) AS total_depositos FROM deposito;
