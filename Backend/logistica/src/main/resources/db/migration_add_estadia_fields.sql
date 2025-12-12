-- Migración: Agregar campo para tracking de estadía en depósito
-- Fecha: 2025-11-28
-- Descripción: Agrega campo fecha_hora_llegada_deposito a la tabla tramo
--              para calcular el tiempo muerto y costo de estadía en depósitos

-- Agregar columna para registrar cuando el contenedor llega al depósito
ALTER TABLE tramo 
ADD COLUMN fecha_hora_llegada_deposito VARCHAR(255);

-- Comentarios sobre el uso:
-- fecha_hora_llegada_deposito: Se establece cuando finaliza un tramo que tiene depositoDestino
-- El costo de estadía se calcula dinámicamente usando:
--   - Fecha de llegada (fecha_hora_llegada_deposito del tramo que llegó al depósito)
--   - Fecha de salida (fecha_hora_inicio del tramo siguiente)
--   - Costo diario del depósito (costoEstadiaDiario de la tabla deposito)
-- Fórmula: días × costoEstadiaDiario del depósito
