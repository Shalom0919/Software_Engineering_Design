-- ============================================================================
-- 『鲜厨管家』种子数据：食材字典与两个管理员账号（W0，成员 A）
-- docker-compose 在 schema.sql 之后作为第二个初始化脚本执行；只在库首次初始化时运行。
-- 管理员不开放注册（API-AUTH-09）。下面两个账号的初始密码都是 Admin2026（BCrypt 哈希），
-- 只用于本地与演示环境；正式部署后请立即用账密修改接口或直接改库替换。
-- 字典标准名称与原型、官方菜谱配料名保持一致，菜谱配料用同样的名称才能命中（sysadmin.match 精确匹配）。
-- ============================================================================

USE `freshchef`;
SET NAMES utf8mb4;

INSERT IGNORE INTO `user_account` (`username`, `password_hash`, `role`, `account_status`, `failed_count`) VALUES
  ('sysadmin',     '$2a$10$Oepcn6BHOs6x0ZlDuYCvXeabvy9OEsyPC7LZHdpY4jG9mD8QxtcKO', 'SYSTEM_ADMIN',  'NORMAL', 0),
  ('contentadmin', '$2a$10$Oepcn6BHOs6x0ZlDuYCvXeabvy9OEsyPC7LZHdpY4jG9mD8QxtcKO', 'CONTENT_ADMIN', 'NORMAL', 0);

-- 列：标准名称、类型、品类、默认分区、冷藏/冷冻/常温默认保质期（天，可空）、基本单位、单人日耗速（按基本单位）
INSERT IGNORE INTO `food_dict_item`
  (`std_name`, `item_type`, `category`, `default_zone`, `fridge_default_days`, `freezer_default_days`, `ambient_default_days`, `base_unit`, `daily_rate_per_person`) VALUES
  -- 蔬菜
  ('番茄',     'FOOD', 'VEGETABLE', 'FRIDGE',  7,   NULL, 3,    'g',  100.0000),
  ('菠菜',     'FOOD', 'VEGETABLE', 'FRIDGE',  3,   NULL, 1,    'g',   80.0000),
  ('西兰花',   'FOOD', 'VEGETABLE', 'FRIDGE',  5,   30,   2,    'g',   80.0000),
  ('生菜',     'FOOD', 'VEGETABLE', 'FRIDGE',  4,   NULL, 1,    'g',   60.0000),
  ('黄瓜',     'FOOD', 'VEGETABLE', 'FRIDGE',  7,   NULL, 3,    'g',   80.0000),
  ('土豆',     'FOOD', 'VEGETABLE', 'AMBIENT', 30,  NULL, 14,   'g',  100.0000),
  ('胡萝卜',   'FOOD', 'VEGETABLE', 'FRIDGE',  14,  NULL, 5,    'g',   50.0000),
  ('洋葱',     'FOOD', 'VEGETABLE', 'AMBIENT', 30,  NULL, 14,   'g',   40.0000),
  ('青椒',     'FOOD', 'VEGETABLE', 'FRIDGE',  7,   NULL, 3,    'g',   50.0000),
  ('葱',       'FOOD', 'VEGETABLE', 'FRIDGE',  7,   30,   2,    'g',   10.0000),
  ('姜',       'FOOD', 'VEGETABLE', 'AMBIENT', 21,  NULL, 14,   'g',    5.0000),
  ('蒜',       'FOOD', 'VEGETABLE', 'AMBIENT', 30,  NULL, 30,   'g',    5.0000),
  -- 水果
  ('苹果',     'FOOD', 'FRUIT',     'FRIDGE',  30,  NULL, 7,    '个',   0.5000),
  ('香蕉',     'FOOD', 'FRUIT',     'AMBIENT', NULL, NULL, 4,   '个',   0.5000),
  ('橙子',     'FOOD', 'FRUIT',     'FRIDGE',  21,  NULL, 7,    '个',   0.5000),
  -- 肉类与水产
  ('五花肉',   'FOOD', 'MEAT',      'FREEZER', 3,   90,   NULL, 'g',   50.0000),
  ('猪肉末',   'FOOD', 'MEAT',      'FREEZER', 2,   90,   NULL, 'g',   40.0000),
  ('牛肉',     'FOOD', 'MEAT',      'FREEZER', 3,   180,  NULL, 'g',   40.0000),
  ('鸡胸肉',   'FOOD', 'MEAT',      'FREEZER', 2,   180,  NULL, 'g',   50.0000),
  ('鸡翅',     'FOOD', 'MEAT',      'FREEZER', 2,   180,  NULL, 'g',   40.0000),
  ('虾仁',     'FOOD', 'SEAFOOD',   'FREEZER', 1,   90,   NULL, 'g',   30.0000),
  ('带鱼',     'FOOD', 'SEAFOOD',   'FREEZER', 1,   90,   NULL, 'g',   30.0000),
  -- 蛋奶与豆制品
  ('鸡蛋',     'FOOD', 'EGG_DAIRY', 'FRIDGE',  30,  NULL, 10,   '个',   1.0000),
  ('牛奶',     'FOOD', 'EGG_DAIRY', 'FRIDGE',  7,   NULL, NULL, 'ml', 250.0000),
  ('酸奶',     'FOOD', 'EGG_DAIRY', 'FRIDGE',  14,  NULL, NULL, 'ml', 100.0000),
  ('淡奶油',   'FOOD', 'EGG_DAIRY', 'FRIDGE',  7,   NULL, NULL, 'ml',  10.0000),
  ('嫩豆腐',   'FOOD', 'SOY',       'FRIDGE',  3,   NULL, NULL, 'g',   50.0000),
  -- 主食
  ('大米',     'FOOD', 'STAPLE',    'AMBIENT', NULL, NULL, 365, 'g',  150.0000),
  ('面粉',     'FOOD', 'STAPLE',    'AMBIENT', NULL, NULL, 180, 'g',   50.0000),
  ('挂面',     'FOOD', 'STAPLE',    'AMBIENT', NULL, NULL, 365, 'g',   50.0000),
  ('速冻水饺', 'FOOD', 'STAPLE',    'FREEZER', NULL, 180,  NULL, 'g',  60.0000),
  ('红薯粉条', 'FOOD', 'STAPLE',    'AMBIENT', NULL, NULL, 365, 'g',   20.0000),
  -- 调料
  ('盐',       'FOOD', 'SEASONING', 'AMBIENT', NULL, NULL, 365, 'g',    5.0000),
  ('白糖',     'FOOD', 'SEASONING', 'AMBIENT', NULL, NULL, 365, 'g',    5.0000),
  ('冰糖',     'FOOD', 'SEASONING', 'AMBIENT', NULL, NULL, 365, 'g',    2.0000),
  ('生抽',     'FOOD', 'SEASONING', 'AMBIENT', 180, NULL, 180,  'ml',  10.0000),
  ('料酒',     'FOOD', 'SEASONING', 'AMBIENT', NULL, NULL, 180, 'ml',   5.0000),
  ('食用油',   'FOOD', 'SEASONING', 'AMBIENT', NULL, NULL, 365, 'ml',  25.0000),
  ('香油',     'FOOD', 'SEASONING', 'AMBIENT', NULL, NULL, 180, 'ml',   2.0000),
  ('淀粉',     'FOOD', 'SEASONING', 'AMBIENT', NULL, NULL, 365, 'g',    3.0000),
  ('八角',     'FOOD', 'SEASONING', 'AMBIENT', NULL, NULL, 365, 'g',    0.5000),
  ('白芝麻',   'FOOD', 'SEASONING', 'AMBIENT', NULL, NULL, 180, 'g',    1.0000),
  ('虾皮',     'FOOD', 'SEAFOOD',   'FRIDGE',  60,  180,  NULL, 'g',    3.0000),
  -- 日用品（非食材：不设分区、保质期与日耗速）
  ('抽纸',     'NON_FOOD', 'HOUSEHOLD', NULL, NULL, NULL, NULL, '包',  NULL),
  ('洗洁精',   'NON_FOOD', 'HOUSEHOLD', NULL, NULL, NULL, NULL, '瓶',  NULL),
  ('垃圾袋',   'NON_FOOD', 'HOUSEHOLD', NULL, NULL, NULL, NULL, '包',  NULL),
  ('保鲜袋',   'NON_FOOD', 'HOUSEHOLD', NULL, NULL, NULL, NULL, '盒',  NULL);
