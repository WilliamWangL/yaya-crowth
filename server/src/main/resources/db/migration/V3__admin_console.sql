-- 后台管理端：管理员账号、提现复核轨迹、生长标准版本与演示数据
SET NAMES utf8mb4;

CREATE TABLE admin_user (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username VARCHAR(32) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  display_name VARCHAR(32) NOT NULL,
  role VARCHAR(24) NOT NULL DEFAULT 'CONTENT' COMMENT 'SUPER_ADMIN/CONTENT/OPS/FINANCE',
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  last_login_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 演示密码统一为 admin123（BCrypt）
INSERT INTO admin_user (id, username, password_hash, display_name, role) VALUES
  (1, 'admin', '$2a$10$olLrjEp35RzeUETz7ZoRsO5Xg8lGVT/EL4fIVSVFWhFSv0ffsRxtW', '周行', 'SUPER_ADMIN'),
  (2, 'linlan', '$2a$10$olLrjEp35RzeUETz7ZoRsO5Xg8lGVT/EL4fIVSVFWhFSv0ffsRxtW', '林岚', 'CONTENT'),
  (3, 'zhaoke', '$2a$10$olLrjEp35RzeUETz7ZoRsO5Xg8lGVT/EL4fIVSVFWhFSv0ffsRxtW', '赵可', 'OPS'),
  (4, 'zhenglin', '$2a$10$olLrjEp35RzeUETz7ZoRsO5Xg8lGVT/EL4fIVSVFWhFSv0ffsRxtW', '郑霖', 'FINANCE');

ALTER TABLE user_withdraw
  ADD COLUMN first_review_by BIGINT UNSIGNED DEFAULT NULL AFTER idempotency_key,
  ADD COLUMN first_review_at DATETIME DEFAULT NULL AFTER first_review_by,
  ADD COLUMN second_review_by BIGINT UNSIGNED DEFAULT NULL AFTER first_review_at,
  ADD COLUMN second_review_at DATETIME DEFAULT NULL AFTER second_review_by,
  ADD COLUMN paid_at DATETIME DEFAULT NULL AFTER second_review_at;

ALTER TABLE affiliate_order
  ADD COLUMN click_id VARCHAR(40) DEFAULT NULL AFTER product_id;

CREATE TABLE growth_standard (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(48) NOT NULL,
  name VARCHAR(64) NOT NULL,
  indicator VARCHAR(16) NOT NULL COMMENT 'HEIGHT/WEIGHT/HEAD',
  version VARCHAR(16) NOT NULL,
  gender VARCHAR(8) NOT NULL COMMENT 'BOY/GIRL',
  age_min INT NOT NULL,
  age_max INT NOT NULL,
  measure_method VARCHAR(64) DEFAULT NULL,
  source VARCHAR(128) NOT NULL,
  checksum VARCHAR(64) DEFAULT NULL,
  effective_date DATE NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED/PENDING/DISABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_code_version (code, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO growth_standard
  (code, name, indicator, version, gender, age_min, age_max, measure_method, source, checksum, effective_date, status)
VALUES
  ('WHO2006-LHFA-B', 'WHO 2006 身长/身高-年龄', 'HEIGHT', 'v1.0', 'BOY', 0, 60, '卧位 0–24 月', 'WHO Child Growth Standards', 'a91f…3c2e', '2026-09-01', 'ENABLED'),
  ('WHO2006-LHFA-G', 'WHO 2006 身长/身高-年龄', 'HEIGHT', 'v1.0', 'GIRL', 0, 60, '卧位 0–24 月', 'WHO Child Growth Standards', 'b73d…8a10', '2026-09-01', 'ENABLED'),
  ('WHO2006-WFA-B', 'WHO 2006 体重-年龄', 'WEIGHT', 'v1.0', 'BOY', 0, 120, NULL, 'WHO Child Growth Standards', 'c14e…9f77', '2026-09-01', 'ENABLED'),
  ('CN2015-HC-B', '中国儿童头围-年龄', 'HEAD', 'v1.0', 'BOY', 0, 84, NULL, '中国儿童生长发育标准', 'd22b…7e41', '2026-09-15', 'PENDING'),
  ('WHO2006-LHFA-B', 'WHO 2006 身长/身高-年龄', 'HEIGHT', 'v0.9', 'BOY', 0, 60, '卧位 0–24 月', 'WHO Child Growth Standards', '8a0c…11bd', '2026-06-01', 'DISABLED');

-- 食谱审核队列演示
UPDATE food_recipe SET status = 'PENDING_REVIEW' WHERE id = 4;
UPDATE food_recipe SET status = 'NEEDS_INFO' WHERE id = 5;
UPDATE food_recipe SET status = 'PENDING_REVIEW' WHERE id = 6;

INSERT INTO food_ingredient (id, name) VALUES (17, '三文鱼'), (18, '北豆腐');

INSERT INTO food_recipe (id, title, subtitle, months_min, minutes, difficulty, tags, summary, tip, status)
VALUES (7, '三文鱼豆腐羹', '优质蛋白与 DHA 的双重搭配', 8, 20, 'MEDIUM', 'DHA,优质蛋白',
        '三文鱼与嫩豆腐蒸成细腻羹状，口感滑嫩，适合练习吞咽。',
        '鱼类属于常见过敏原，首次添加需单一引入并观察 3 天；食用前请再次确认鱼刺已完全去除。', 'PENDING_REVIEW');

INSERT INTO food_recipe_ingredient (recipe_id, ingredient_id, amount, unit, sort) VALUES
  (7, 17, 25, 'g', 1), (7, 18, 40, 'g', 2), (7, 3, 60, 'ml', 3);

INSERT INTO food_recipe_step (recipe_id, step_no, content) VALUES
  (7, 1, '三文鱼仔细去刺后切碎，嫩豆腐焯水 1 分钟后压成泥。'),
  (7, 2, '两者混合加入温水搅匀，过筛一次口感更细。'),
  (7, 3, '水开后小火蒸 8 分钟，放温至 40℃ 左右再喂。');

INSERT INTO food_recipe_allergen (recipe_id, allergen_id) VALUES (7, 1), (7, 3);

-- 商品状态演示
UPDATE product_info SET status = 'OFF_SHELF' WHERE id = 4;
UPDATE product_info SET status = 'PENDING_REVIEW' WHERE id = 6;

-- 第二位演示用户与宝宝
INSERT INTO sys_user (id, nickname) VALUES (2, '柚子爸爸');
INSERT INTO sys_user_wechat (user_id, openid) VALUES (2, 'demo_openid_2');
INSERT INTO baby_profile (id, user_id, nickname, gender, birthday, birth_height_cm, birth_weight_kg, relation)
VALUES (2, 2, '柚子', 'BOY', '2026-05-20', 51.20, 3.40, '爸爸');

INSERT INTO baby_growth_record
  (baby_id, measured_at, measurement_type, height_cm, weight_kg, head_circumference_cm, recorder, source)
VALUES
  (2, '2026-05-20', 'LYING_LENGTH', 51.20, 3.40, 34.80, '爸爸', 'CLINIC'),
  (2, '2026-08-20', 'LYING_LENGTH', 63.10, 7.00, 42.00, '爸爸', 'SELF'),
  (2, '2026-11-20', 'LYING_LENGTH', 68.90, 8.60, 44.10, '爸爸', 'SELF');

-- 联盟订单（含无法归因与已冲正演示）
INSERT INTO affiliate_order
  (platform_id, platform_order_id, user_id, product_id, click_id, title, order_amount, commission_amount, status, ordered_at, confirmed_at, settled_at)
VALUES
  (1, 'TB20261125008812', 0, NULL, NULL, '婴儿恒温调奶器 智能保温 1.2L', 129.00, 6.45, 'PENDING', '2026-11-25 10:12:00', NULL, NULL),
  (2, 'JD20261125003210', 2, NULL, 'clk_2M9XQ1', '辅食硅胶软勺 2 支装', 29.90, 1.20, 'SETTLED', '2026-11-25 09:40:00', '2026-11-25 10:00:00', '2026-11-25 10:30:00'),
  (3, 'PDD20261124007721', 2, 3, 'clk_7T2B4N', '婴儿手口湿巾 80 抽×6 包 无香型', 19.90, 0.84, 'SETTLED', '2026-11-24 21:06:00', '2026-11-25 08:00:00', '2026-11-25 09:00:00'),
  (1, 'TB20261124006108', 2, NULL, 'clk_5C8J0L', '宝宝成长纪念相册 可写式', 45.00, 0.00, 'INVALID', '2026-11-24 16:22:00', NULL, NULL),
  (2, 'JD20261124001988', 0, NULL, NULL, '婴儿洗衣液 1L 无香型', 39.90, 1.60, 'PENDING', '2026-11-24 11:08:00', NULL, NULL),
  (1, 'TB20261123004419', 1, 2, 'clk_1Q6W3E', '婴儿防胀气奶瓶 240ml', 88.00, -2.40, 'REVERSED', '2026-11-23 20:15:00', NULL, NULL);

INSERT INTO user_rebate (user_id, order_id, platform_order_id, title, amount, status, available_at)
SELECT o.user_id, o.id, o.platform_order_id, o.title, ABS(o.commission_amount),
       CASE o.status WHEN 'SETTLED' THEN 'SETTLED' WHEN 'REVERSED' THEN 'REVERSED'
            WHEN 'INVALID' THEN 'INVALID' ELSE 'PENDING' END,
       CASE WHEN o.status = 'SETTLED' THEN o.settled_at ELSE NULL END
FROM affiliate_order o
WHERE o.user_id = 2;

INSERT INTO user_wallet (user_id, settled_amount, pending_amount, withdrawing_amount)
VALUES (2, 2.04, 0.00, 32.80);

-- 提现审核演示（withdrawing 与 REVIEWING/REVIEWED 金额保持一致）
INSERT INTO user_withdraw
  (withdraw_no, user_id, amount, status, method, account_token, idempotency_key, remark,
   created_at, first_review_by, first_review_at, paid_at)
VALUES
  ('WD20261125000011', 1, 12.80, 'REVIEWED', 'WECHAT', 'wx_***28', 'seed-wd-11', '初审通过，待复核',
   '2026-11-25 09:58:00', 4, '2026-11-25 10:05:00', NULL),
  ('WD20261125000012', 2, 32.80, 'REVIEWING', 'WECHAT', 'wx_***66', 'seed-wd-12', '余额冻结成功',
   '2026-11-25 10:26:00', NULL, NULL, NULL),
  ('WD20261123000029', 1, 20.00, 'PAID', 'WECHAT', 'wx_***28', 'seed-wd-29', '已打款',
   '2026-11-23 09:20:00', 4, '2026-11-23 09:40:00', '2026-11-23 10:00:00'),
  ('WD20261124000037', 2, 5.00, 'REJECTED', 'WECHAT', 'wx_***66', 'seed-wd-37', '账户信息不完整，已解冻退回',
   '2026-11-24 14:10:00', 4, '2026-11-24 14:30:00', NULL);

-- 推广点击趋势演示
INSERT INTO affiliate_click
  (click_id, user_id, product_id, platform_id, source, scene, redirect_url, expires_at, created_at)
VALUES
  ('clk_seed0000000000000001', 1, 1, 1, 'INDEX', 'feed', 'https://s.click.example.com/yaya/taobao?product_id=1', '2026-11-20 10:00:00', '2026-11-19 10:00:00'),
  ('clk_seed0000000000000002', 2, 2, 2, 'INDEX', 'feed', 'https://s.click.example.com/yaya/jd?product_id=2', '2026-11-20 18:00:00', '2026-11-19 18:00:00'),
  ('clk_seed0000000000000003', 1, 3, 3, 'SHOP', 'list', 'https://s.click.example.com/yaya/pdd?product_id=3', '2026-11-22 09:00:00', '2026-11-21 09:00:00'),
  ('clk_seed0000000000000004', 1, 4, 1, 'SHOP', 'detail', 'https://s.click.example.com/yaya/taobao?product_id=4', '2026-11-23 12:00:00', '2026-11-22 12:00:00'),
  ('clk_seed0000000000000005', 2, 5, 2, 'INDEX', 'feed', 'https://s.click.example.com/yaya/jd?product_id=5', '2026-11-23 15:00:00', '2026-11-22 15:00:00'),
  ('clk_seed0000000000000006', 1, 6, 3, 'SHOP', 'list', 'https://s.click.example.com/yaya/pdd?product_id=6', '2026-11-24 11:00:00', '2026-11-23 11:00:00'),
  ('clk_seed0000000000000007', 2, 1, 1, 'INDEX', 'feed', 'https://s.click.example.com/yaya/taobao?product_id=1', '2026-11-25 08:00:00', '2026-11-24 08:00:00'),
  ('clk_seed0000000000000008', 1, 2, 2, 'SHOP', 'detail', 'https://s.click.example.com/yaya/jd?product_id=2', '2026-11-25 10:00:00', '2026-11-25 09:00:00'),
  ('clk_seed0000000000000009', 2, 3, 3, 'SHOP', 'list', 'https://s.click.example.com/yaya/pdd?product_id=3', '2026-11-25 11:00:00', '2026-11-25 10:20:00');

INSERT INTO sys_config (cfg_key, cfg_value, remark) VALUES
  ('content.review.checklist', '适用月龄、食材克数、质地、过敏原、窒息风险提示、营养来源', '食谱发布前人工审核要点'),
  ('withdraw.review.double', '1', '提现是否强制双人复核'),
  ('affiliate.attribution.window.hours', '24', '联盟订单归因窗口（小时）'),
  ('growth.percentile.p3p97', '1', '是否展示 P3/P97 参考带');
