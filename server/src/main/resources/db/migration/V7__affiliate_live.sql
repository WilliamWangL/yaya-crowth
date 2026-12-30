-- 真实联盟转链所需的外部商品标识：京东 skuId / 拼多多 goods_sign，及商品（券）链接
ALTER TABLE product_info
  ADD COLUMN external_id VARCHAR(128) DEFAULT NULL COMMENT '京东 skuId / 拼多多 goods_sign' AFTER tags,
  ADD COLUMN external_url VARCHAR(1024) DEFAULT NULL COMMENT '商品链接或优惠券链接（京东转链可用）' AFTER external_id;