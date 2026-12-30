-- 联盟转链与点击归因字段：点击时才生成推广链接，并记录平台侧归因参数
ALTER TABLE affiliate_click
  ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'READY' AFTER client_request_id,
  ADD COLUMN tracking_type VARCHAR(32) DEFAULT NULL AFTER status,
  ADD COLUMN tracking_value VARCHAR(128) DEFAULT NULL AFTER tracking_type,
  ADD COLUMN jump_type VARCHAR(16) DEFAULT NULL AFTER tracking_value,
  ADD COLUMN mini_app_id VARCHAR(64) DEFAULT NULL AFTER jump_type,
  ADD COLUMN mini_path VARCHAR(512) DEFAULT NULL AFTER mini_app_id,
  ADD COLUMN copy_text VARCHAR(512) DEFAULT NULL AFTER redirect_url,
  ADD COLUMN error_msg VARCHAR(255) DEFAULT NULL AFTER copy_text,
  ADD UNIQUE KEY uk_user_request (user_id, client_request_id);

-- 历史演示数据视为转链成功
UPDATE affiliate_click SET status = 'READY', jump_type = 'H5' WHERE jump_type IS NULL;
