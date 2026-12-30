-- 演示数据：账号 demo_openid / 宝宝小满 / 成长记录 / 食谱 / 商品 / 返利
SET NAMES utf8mb4;

INSERT INTO sys_user (id, nickname) VALUES (1, '芽芽妈妈');
INSERT INTO sys_user_wechat (user_id, openid) VALUES (1, 'demo_openid');

INSERT INTO baby_profile (id, user_id, nickname, gender, birthday, birth_height_cm, birth_weight_kg, relation)
VALUES (1, 1, '小满', 'GIRL', '2026-03-18', 50.00, 3.25, '妈妈');

INSERT INTO baby_growth_record
  (id, baby_id, measured_at, measurement_type, height_cm, weight_kg, head_circumference_cm, remark, recorder, source)
VALUES
  (1, 1, '2026-03-18', 'LYING_LENGTH', 50.00, 3.25, 34.00, '出生身长（医院测量）', '妈妈', 'CLINIC'),
  (2, 1, '2026-06-18', 'LYING_LENGTH', 60.20, 6.00, 39.80, '3 月龄体检', '妈妈', 'CLINIC'),
  (3, 1, '2026-07-18', 'LYING_LENGTH', 62.40, 6.60, 40.90, NULL, '妈妈', 'SELF'),
  (4, 1, '2026-08-18', 'LYING_LENGTH', 64.20, 7.10, 41.70, NULL, '爸爸', 'COLLAB'),
  (5, 1, '2026-09-18', 'LYING_LENGTH', 65.90, 7.50, 42.30, NULL, '妈妈', 'SELF'),
  (6, 1, '2026-10-18', 'LYING_LENGTH', 67.30, 7.90, 42.90, NULL, '妈妈', 'SELF'),
  (7, 1, '2026-11-18', 'LYING_LENGTH', 68.60, 8.20, 43.40, '社区体检，卧位身长', '妈妈', 'SELF');

INSERT INTO food_recipe (id, title, subtitle, months_min, minutes, difficulty, tags, summary, tip)
VALUES
  (1, '南瓜小米糊', '自然回甜的入门米糊', 6, 15, 'EASY', '高铁,易消化', '南瓜自然回甜，小米温和好吸收，适合刚开始接触辅食的宝宝。', '首次尝试南瓜时单独添加，连续观察 3 天有无皮疹、腹泻。'),
  (2, '西兰花土豆泥', '绵密口感，补充维生素 C', 7, 20, 'EASY', '蔬菜,维生素C', '西兰花富含维生素 C 与膳食纤维，搭配土豆口感绵密。', '西兰花梗纤维较粗，8 月龄前只取花球部分。'),
  (3, '鳕鱼胡萝卜粥', '刺少肉嫩，尝试鱼类', 8, 25, 'MEDIUM', 'DHA,补铁', '鳕鱼刺少肉嫩，是宝宝尝试鱼类的常见选择。', '鱼类属于常见过敏原，首次添加量控制在 1 小勺并观察 3 天。'),
  (4, '蛋黄豆腐羹', '滑嫩易吞咽', 8, 18, 'EASY', '优质蛋白,软嫩', '蛋黄与嫩豆腐搭配，口感滑嫩，适合练习吞咽。', '蛋类、大豆均为常见过敏原，建议在白天添加便于观察。'),
  (5, '苹果山药蒸糕', '练抓握的手指食物', 10, 30, 'MEDIUM', '手指食物,无糖', '锻炼抓握的软蒸糕，不加糖也自带苹果清甜。', '切成成人小指粗细的条状，方便宝宝抓握。'),
  (6, '牛肉时蔬软饭', '接近家庭餐的主食', 12, 35, 'MEDIUM', '补铁,主食', '牛肉含血红素铁，搭配时蔬做成软饭，接近家庭餐。', '1 岁内不加盐、酱油，可用洋葱天然提味。');

INSERT INTO food_ingredient (id, name) VALUES
  (1, '贝贝南瓜'), (2, '小米'), (3, '温水'), (4, '西兰花'), (5, '土豆'), (6, '配方奶'),
  (7, '鳕鱼'), (8, '胡萝卜'), (9, '大米'), (10, '熟蛋黄'), (11, '嫩豆腐'), (12, '苹果'),
  (13, '铁棍山药'), (14, '低筋面粉'), (15, '牛里脊'), (16, '西葫芦');

INSERT INTO food_recipe_ingredient (recipe_id, ingredient_id, amount, unit, sort) VALUES
  (1, 1, 50, 'g', 1), (1, 2, 15, 'g', 2), (1, 3, 120, 'ml', 3),
  (2, 4, 40, 'g', 1), (2, 5, 60, 'g', 2), (2, 6, 30, 'ml', 3),
  (3, 7, 25, 'g', 1), (3, 8, 30, 'g', 2), (3, 9, 20, 'g', 3),
  (4, 10, 1, '个', 1), (4, 11, 40, 'g', 2), (4, 3, 60, 'ml', 3),
  (5, 12, 60, 'g', 1), (5, 13, 80, 'g', 2), (5, 14, 25, 'g', 3),
  (6, 15, 30, 'g', 1), (6, 9, 35, 'g', 2), (6, 16, 25, 'g', 3);

INSERT INTO food_recipe_step (recipe_id, step_no, content) VALUES
  (1, 1, '小米淘洗后浸泡 20 分钟，南瓜去皮切小块。'),
  (1, 2, '小米加水小火煮 10 分钟至开花，加入南瓜继续煮 5 分钟。'),
  (1, 3, '稍放凉后用料理棒打成细腻糊状，温度降至 40℃ 左右再喂。'),
  (2, 1, '西兰花淡盐水浸泡 10 分钟后冲洗干净，取花朵部分。'),
  (2, 2, '土豆去皮切块，与西兰花一起蒸 12 分钟至软烂。'),
  (2, 3, '加入配方奶压成泥，过筛一次口感更细。'),
  (3, 1, '大米提前浸泡 30 分钟，加水煮成软烂粥底。'),
  (3, 2, '鳕鱼蒸 8 分钟，仔细去刺后压碎；胡萝卜蒸熟压泥。'),
  (3, 3, '将鳕鱼与胡萝卜拌入粥中，再煮 2 分钟即可。'),
  (4, 1, '蛋黄压碎，嫩豆腐焯水 1 分钟后压成泥。'),
  (4, 2, '两者混合加入温水调匀，小火蒸 8 分钟。'),
  (4, 3, '放温后滴 1 滴核桃油即可。'),
  (5, 1, '山药蒸熟压泥，苹果擦成细丝。'),
  (5, 2, '混合面粉搅拌至无干粉，倒入模具八分满。'),
  (5, 3, '水开后蒸 15 分钟，焖 3 分钟再开盖脱模。'),
  (6, 1, '牛肉逆纹切末，用少量淀粉抓匀；西葫芦切小丁。'),
  (6, 2, '大米煮至八成熟，加入牛肉末煮 8 分钟。'),
  (6, 3, '最后加入西葫芦丁煮 5 分钟，收至软饭状态。');

INSERT INTO food_allergen (id, name) VALUES (1, '鱼类'), (2, '蛋类'), (3, '大豆'), (4, '小麦');
INSERT INTO food_recipe_allergen (recipe_id, allergen_id) VALUES (3, 1), (4, 2), (4, 3), (5, 4);

INSERT INTO user_favorite (user_id, target_type, target_id) VALUES (1, 'RECIPE', 2);

INSERT INTO affiliate_platform (id, code, name) VALUES (1, 'TAOBAO', '淘宝'), (2, 'JD', '京东'), (3, 'PDD', '拼多多');

INSERT INTO product_info (id, platform_id, title, subtitle, price, origin_price, commission_rate, category, tags) VALUES
  (1, 1, '有机高铁米粉 婴儿辅食 6 月龄+ 250g', '天猫超市', 69.00, 89.00, 0.0600, '辅食', '高铁,无添加糖'),
  (2, 2, '宝宝学饮杯 防呛重力球吸管杯 240ml', '京东自营', 89.00, 119.00, 0.0800, '喂养', 'PPSU,防漏'),
  (3, 3, '纯棉纱布浴巾 六层加厚 90×90cm', '洁丽雅旗舰店', 39.90, 59.90, 0.0500, '洗护', 'A类,纯棉'),
  (4, 1, '婴儿润肤霜 无香精 保湿面霜 50g', '红色小象旗舰店', 128.00, 158.00, 0.1000, '洗护', '敏感肌,无香精'),
  (5, 2, '硅胶辅食碗 吸盘防摔 带盖 300ml', 'babycare 京东自营', 79.00, 99.00, 0.0700, '喂养', '食品级硅胶,可蒸煮'),
  (6, 3, '婴儿爬行垫 XPE 双面加厚 180×200cm', '澳乐母婴专营店', 159.00, 229.00, 0.1200, '出行', '可折叠,易清洁');

INSERT INTO affiliate_order
  (id, platform_id, platform_order_id, user_id, product_id, title, order_amount, commission_amount, status, ordered_at, confirmed_at, settled_at)
VALUES
  (1, 1, 'TB202611200001', 1, 1, '有机高铁米粉 婴儿辅食 6 月龄+ 250g', 69.00, 4.14, 'PENDING', '2026-11-20 10:24:00', NULL, NULL),
  (2, 2, 'JD202611180032', 1, 2, '宝宝学饮杯 防呛重力球吸管杯 240ml', 89.00, 7.12, 'CONFIRMED', '2026-11-18 21:02:00', '2026-11-22 09:10:00', NULL),
  (3, 3, 'PDD202611090078', 1, 3, '纯棉纱布浴巾 六层加厚 90×90cm', 39.90, 2.00, 'SETTLED', '2026-11-09 15:41:00', '2026-11-11 10:00:00', '2026-11-20 00:00:00'),
  (4, 1, 'TB202611030014', 1, 4, '婴儿润肤霜 无香精 保湿面霜 50g', 128.00, 12.80, 'SETTLED', '2026-11-03 09:12:00', '2026-11-06 12:00:00', '2026-11-15 00:00:00'),
  (5, 3, 'PDD202611240055', 1, 6, '婴儿爬行垫 XPE 双面加厚 180×200cm', 159.00, 19.08, 'ESTIMATED', '2026-11-24 20:55:00', NULL, NULL),
  (6, 2, 'JD202610280019', 1, 5, '硅胶辅食碗 吸盘防摔 带盖 300ml', 79.00, 5.53, 'INVALID', '2026-10-28 11:30:00', NULL, NULL),
  (7, 1, 'TB202609300006', 1, NULL, '轻便折叠婴儿推车 可坐可躺', 899.00, 26.97, 'SETTLED', '2026-09-30 20:18:00', '2026-10-04 09:00:00', '2026-10-20 00:00:00');

INSERT INTO user_rebate (id, user_id, order_id, platform_order_id, title, amount, status, available_at) VALUES
  (1, 1, 1, 'TB202611200001', '有机高铁米粉 婴儿辅食 6 月龄+ 250g', 4.14, 'PENDING', NULL),
  (2, 1, 2, 'JD202611180032', '宝宝学饮杯 防呛重力球吸管杯 240ml', 7.12, 'CONFIRMED', NULL),
  (3, 1, 3, 'PDD202611090078', '纯棉纱布浴巾 六层加厚 90×90cm', 2.00, 'SETTLED', '2026-11-20 00:00:00'),
  (4, 1, 4, 'TB202611030014', '婴儿润肤霜 无香精 保湿面霜 50g', 12.80, 'WITHDRAWING', '2026-11-15 00:00:00'),
  (5, 1, 5, 'PDD202611240055', '婴儿爬行垫 XPE 双面加厚 180×200cm', 19.08, 'ESTIMATED', NULL),
  (6, 1, 6, 'JD202610280019', '硅胶辅食碗 吸盘防摔 带盖 300ml', 5.53, 'INVALID', NULL),
  (7, 1, 7, 'TB202609300006', '轻便折叠婴儿推车 可坐可躺', 26.97, 'SETTLED', '2026-10-20 00:00:00');

INSERT INTO user_wallet (user_id, settled_amount, pending_amount, withdrawing_amount)
VALUES (1, 28.97, 11.26, 12.80);

INSERT INTO member_plan (code, name, price, period_months, benefits, sort) VALUES
  ('MONTH', '月度会员', 19.90, 1, '["成长曲线进阶对比","辅食计划按月定制","会员专属返利加成"]', 1),
  ('QUARTER', '季度会员', 49.90, 3, '["月度会员全部权益","成长报告 PDF 导出","专属客服优先响应"]', 2),
  ('YEAR', '年度会员', 168.00, 12, '["季度会员全部权益","全年成长报告归档","新功能优先体验"]', 3);

INSERT INTO sys_config (cfg_key, cfg_value, remark) VALUES
  ('growth.standard.version', 'WHO2006', '当前生长标准版本'),
  ('withdraw.min.amount', '1.00', '单次提现最低金额'),
  ('rebate.disclosure', '通过本页链接购买，我们可能获得平台佣金；返利金额以联盟结算为准，预计 30 天内到账。', '返利推广披露文案');
