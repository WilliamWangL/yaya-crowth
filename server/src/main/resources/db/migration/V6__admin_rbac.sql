-- 管理端 RBAC：角色表与内置角色权限种子，admin_user.role 关联 admin_role.code
SET NAMES utf8mb4;

CREATE TABLE admin_role (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code VARCHAR(24) NOT NULL,
  name VARCHAR(32) NOT NULL,
  remark VARCHAR(120) NOT NULL DEFAULT '',
  builtin TINYINT(1) NOT NULL DEFAULT 0 COMMENT '1=内置角色，不可删除',
  permissions TEXT NOT NULL COMMENT '逗号分隔权限键，* 表示全部权限',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 内置角色与 V3 的 admin_user.role 取值一一对应
INSERT INTO admin_role (id, code, name, remark, builtin, permissions) VALUES
  (1, 'SUPER_ADMIN', '超级管理员', '内置角色：拥有全部权限，不可删除或改权', 1, '*'),
  (2, 'CONTENT', '内容运营', '食谱审核与内容发布', 1, 'dashboard,recipes'),
  (3, 'OPS', '订单运营', '商品维护、联盟订单与归因冲正', 1, 'dashboard,products,orders'),
  (4, 'FINANCE', '财务审核', '提现复核打款与返利对账', 1, 'dashboard,orders,withdrawals');