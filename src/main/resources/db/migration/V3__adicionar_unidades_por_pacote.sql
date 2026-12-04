-- Quantas unidades vem em cada pacote vendido (1 = vendido por unidade).
-- Os produtos existentes sao preenchidos pela migracao V4 (Java).
ALTER TABLE produto ADD COLUMN unidades_por_pacote INTEGER NOT NULL DEFAULT 1;
