-- Insertar clientes
INSERT INTO Cliente(nombre, apellido, dni, telefono, email, direccion) VALUES
('Juan','Perez','30123456','3516000000','juanp@gmail.com','Av Colon 123'),
('Mauro','Lopez','33111222','3516111111','mlopez@gmail.com','Bv Illia 89'),
('Lucia','Gomez','29123456','3516222222','lucyg@gmail.com','Obispo Oro 760'),
('Nadia','Castro','31222111','3516333333','nadia.cs@gmail.com','Rondeau 150'),
('Matias','Ponce','30111122','3516444444','matponce@gmail.com','Poeta Lugones 500'),
('Ignacio','Moreno','29119922','3516555555','imoreno@gmail.com','Pueyrredon 323'),
('Leila','Rossi','34123412','3516666666','leila@gmail.com','San Lorenzo 124'),
('Sofia','Suarez','30128877','3516777777','sofi_suarez@gmail.com','Tucuman 502'),
('Diego','Ortega','35111122','3516888888','dortega@gmail.com','La Rioja 22'),
('Carla','Santana','26123123','3516999999','carla.sant@gmail.com','Chacabuco 300');

-- Insertar contenedores (ahora pertenecen a clientes)
INSERT INTO Contenedor(identificacionUnica, peso, volumen, estado, cliente_id) VALUES
('CONT-001', 100.5, 15.0, 'PENDIENTE ENTREGA', 1),
('CONT-002', 120.0, 18.5, 'PENDIENTE ENTREGA', 2),
('CONT-003', 90.0, 12.0, 'PENDIENTE ENTREGA', 3),
('CONT-004', 200.0, 25.0, 'MANTENIMIENTO', 4),
('CONT-005', 150.0, 20.0, 'LISTO', 5),
('CONT-006', 80.0, 10.0, 'PENDIENTE ENTREGA', 6),
('CONT-007', 130.0, 17.0, 'PENDIENTE ENTREGA', 7),
('CONT-008', 140.0, 19.0, 'EN_USO', 8),
('CONT-009', 110.0, 16.0, 'PENDIENTE ENTREGA', 9),
('CONT-010', 160.0, 22.0, 'LISTO', 10);

-- Insertar solicitudes
INSERT INTO Solicitud(numeroSolicitud, costoEstimado, tiempoEstimado, costoFinal, tiempoReal, estado, cliente_id, contenedor_id, idRuta) VALUES
('SOL-001', 1500, 4, 1550, 4.5, 'ENTREGADA', 1, 1, 10),
('SOL-002', 2300, 6, 2400, 6.2, 'ENTREGADA', 2, 2, 11),
('SOL-003', 1800, 5, null, null, 'PROGRAMADA', 3, 3, 12),
('SOL-004', 2500, 7, 2600, 7.3, 'ENTREGADA', 4, 4, 13),
('SOL-005', 2000, 5, null, null, 'BORRADOR', 5, 5, 14),
('SOL-006', 1700, 4, 1750, 4.1, 'ENTREGADA', 6, 6, 15),
('SOL-007', 2100, 6, null, null, 'EN_TRANSITO', 7, 7, 16),
('SOL-008', 1600, 3, 1650, 3.2, 'ENTREGADA', 8, 8, 17),
('SOL-009', 2200, 6, null, null, 'EN_TRANSITO', 9, 9, 18),
('SOL-010', 1400, 3, 1450, 3.1, 'ENTREGADA', 10, 10, 19);
