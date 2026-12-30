-- 订单同步水位线（本服务自有表，业务表结构由主服务 Flyway 管理）
CREATE TABLE IF NOT EXISTS affiliate_sync_state (
  platform_code VARCHAR(16) NOT NULL,
  last_end DATETIME NOT NULL,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (platform_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;