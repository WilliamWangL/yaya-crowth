-- 父母身高：用于遗传靶身高参考，可为空；不对 C 端公开父母身份信息
ALTER TABLE baby_profile
  ADD COLUMN father_height_cm DECIMAL(5,2) DEFAULT NULL AFTER birth_weight_kg,
  ADD COLUMN mother_height_cm DECIMAL(5,2) DEFAULT NULL AFTER father_height_cm;

-- 演示档案补全父母身高，便于身高参考页展示完整形态
UPDATE baby_profile
SET father_height_cm = 178.00, mother_height_cm = 162.00
WHERE id = 1 AND father_height_cm IS NULL AND mother_height_cm IS NULL;
