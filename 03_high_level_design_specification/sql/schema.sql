-- ============================================================================
-- 『鲜厨管家』MySQL 8.0 物理建表脚本（24 张表 + U10 初始系统参数）
-- 对齐基线：03_high_level_design_specification/sections/ch06_database.tex
-- 字符集：utf8mb4 / utf8mb4_0900_ai_ci   引擎：InnoDB   时区：Asia/Shanghai (+08:00)
-- 外键策略：全库采用逻辑外键 + 索引（模块化单体解耦、适配逻辑删除）
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `freshchef`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `freshchef`;

SET NAMES utf8mb4;
SET time_zone = '+08:00';

-- ============================================================================
-- 子系统一：用户与权限管理（4 张表）
-- ============================================================================

-- 1. user_account（写入模块：auth）
CREATE TABLE IF NOT EXISTS `user_account` (
  `user_id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户主键编号',
  `username`        VARCHAR(32)  NULL     COMMENT '登录名（4~16位，与open_id至少一个非空）',
  `password_hash`   VARCHAR(100) NULL     COMMENT 'BCrypt加盐密码哈希（微信初建号可空）',
  `open_id`         VARCHAR(64)  NULL     COMMENT '绑定微信OpenID（跨账号不可复用）',
  `role`            VARCHAR(20)  NOT NULL COMMENT '角色：USER/CONTENT_ADMIN/SYSTEM_ADMIN',
  `account_status`  VARCHAR(16)  NOT NULL DEFAULT 'NORMAL' COMMENT '账号状态：NORMAL/LOCKED/BANNED',
  `failed_count`    INT          NOT NULL DEFAULT 0 COMMENT '连续密码错误次数',
  `lock_until`      DATETIME     NULL     COMMENT '临时锁定到期时间',
  `session_version` BIGINT       NOT NULL DEFAULT 1 COMMENT '会话版本号（封禁/改密递增吊销旧令牌）',
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_user_account_username` (`username`),
  UNIQUE KEY `uk_user_account_open_id` (`open_id`),
  KEY `idx_user_account_role_status` (`role`, `account_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户账号与登录风控表';

-- 2. user_profile（写入模块：profile）
CREATE TABLE IF NOT EXISTS `user_profile` (
  `id`             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键编号',
  `user_id`        BIGINT      NOT NULL COMMENT '所属普通用户编号（逻辑FK->user_account.user_id）',
  `nickname`       VARCHAR(32) NOT NULL COMMENT '用户昵称（2~12字）',
  `household_size` TINYINT     NOT NULL DEFAULT 2 COMMENT '当前居家用餐人数（1~10）',
  `allergies`      JSON        NULL     COMMENT '个人忌口与过敏原标签JSON数组',
  `reminder_time`  TIME        NOT NULL DEFAULT '09:00:00' COMMENT '每日临期提醒时刻',
  `created_at`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_profile_user_id` (`user_id`),
  KEY `idx_user_profile_reminder_time` (`reminder_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='普通用户偏好与居家人数表';

-- 3. system_config（写入模块：sysadmin）
CREATE TABLE IF NOT EXISTS `system_config` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键编号',
  `config_key`   VARCHAR(64)  NOT NULL COMMENT '参数键名（U10固定10键）',
  `config_value` VARCHAR(128) NOT NULL COMMENT '当前生效参数值',
  `value_type`   VARCHAR(16)  NOT NULL DEFAULT 'INT' COMMENT '值类型：INT/DECIMAL/TEXT',
  `description`  VARCHAR(255) NOT NULL COMMENT '参数用途与合法区间说明',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_system_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='全局可热配系统参数表';

-- 4. food_dict_item（写入模块：sysadmin）
CREATE TABLE IF NOT EXISTS `food_dict_item` (
  `dict_id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '字典项主键编号',
  `std_name`              VARCHAR(64)   NOT NULL COMMENT '标准商品名称',
  `item_type`             VARCHAR(16)   NOT NULL COMMENT '物品类型：FOOD/NON_FOOD',
  `category`              VARCHAR(24)   NOT NULL COMMENT '共用11品类枚举（U25）',
  `default_zone`          VARCHAR(16)   NULL     COMMENT '默认存放分区：FRIDGE/FREEZER/AMBIENT（U27）',
  `fridge_default_days`   INT           NULL     COMMENT '冷藏默认保质期天数（1~365）',
  `freezer_default_days`  INT           NULL     COMMENT '冷冻默认保质期天数（1~365）',
  `ambient_default_days`  INT           NULL     COMMENT '常温默认保质期天数（1~365，可空，U3）',
  `base_unit`             VARCHAR(16)   NULL     COMMENT '基本计量单位枚举',
  `daily_rate_per_person` DECIMAL(12,4) NULL     COMMENT '单人日耗速参考基准值（按基本单位）',
  `deleted`               TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0正常/1已删',
  `created_at`            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`dict_id`),
  UNIQUE KEY `uk_food_dict_std_name` (`std_name`),
  KEY `idx_food_dict_type_category` (`item_type`, `category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标准食材与日用品字典表';

-- ============================================================================
-- 子系统二：冰箱库存与临期预警（4 张表）
-- ============================================================================

-- 5. food_item（写入模块：inventory）
CREATE TABLE IF NOT EXISTS `food_item` (
  `food_id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '食材批次主键编号',
  `user_id`            BIGINT        NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `dict_id`            BIGINT        NULL     COMMENT '关联标准字典编号（逻辑FK->food_dict_item.dict_id）',
  `family_space_id`    BIGINT        NULL     COMMENT '预留家庭空间编号（U19，本期恒空）',
  `pre_entry_item_id`  BIGINT        NULL     COMMENT '来源预录入条目编号（手录为空，逻辑FK->pre_entry_item.pre_id）',
  `name`               VARCHAR(64)   NOT NULL COMMENT '食材名称（1~20字）',
  `category`           VARCHAR(24)   NOT NULL COMMENT '食材品类枚举（U25）',
  `storage_zone`       VARCHAR(16)   NOT NULL COMMENT '存放分区：FRIDGE/FREEZER/AMBIENT',
  `quantity`           DECIMAL(10,2) NOT NULL COMMENT '当前剩余数量（基本单位）',
  `initial_quantity`   DECIMAL(10,2) NOT NULL COMMENT '初始入库数量（用于折算标准份数）',
  `unit`               VARCHAR(16)   NOT NULL COMMENT '计量单位枚举',
  `price`              DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '批次购入总金额（元）',
  `purchase_date`      DATE          NOT NULL COMMENT '购买日期（决定账单归属月份）',
  `expire_date`        DATE          NOT NULL COMMENT '过期日期（东八区自然日）',
  `status`             VARCHAR(16)   NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/NEAR/URGENT/OVERDUE/CONSUMED/DISCARDED',
  `overdue_days`       INT           NOT NULL DEFAULT 0 COMMENT '已超期天数',
  `first_warned_at`    DATETIME      NULL     COMMENT '首次进入NEAR/URGENT时点（U28，写入后不改）',
  `first_warned_ratio` DECIMAL(5,4)  NULL     COMMENT '首次预警时剩余标准份数占比快照',
  `deleted`            TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
  `created_at`         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`food_id`),
  UNIQUE KEY `uk_food_item_pre_entry_item_id` (`pre_entry_item_id`),
  KEY `idx_food_item_user_status_expire` (`user_id`, `status`, `expire_date`),
  KEY `idx_food_item_user_dict` (`user_id`, `dict_id`),
  KEY `idx_food_item_status_id` (`status`, `food_id`),
  KEY `idx_food_item_user_warned` (`user_id`, `first_warned_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='冰箱全分区食材库存台账表';

-- 6. consumption_log（写入模块：inventory）
CREATE TABLE IF NOT EXISTS `consumption_log` (
  `log_id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '流转流水主键编号',
  `user_id`              BIGINT        NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `food_id`              BIGINT        NOT NULL COMMENT '关联食材批次编号（逻辑FK->food_item.food_id）',
  `dict_id`              BIGINT        NULL     COMMENT '冗余词条编号快照（加速单品耗速查询）',
  `category`             VARCHAR(24)   NOT NULL COMMENT '冗余食材品类快照（加速月报品类聚合）',
  `action_type`          VARCHAR(16)   NOT NULL COMMENT '流转类型：CONSUME/WASTE',
  `quantity`             DECIMAL(10,2) NOT NULL COMMENT '本次消耗或丢弃数量（基本单位）',
  `portion_ratio`        DECIMAL(5,4)  NOT NULL COMMENT '本次折算标准份数占比（0~1）',
  `waste_amount`         DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '过期丢弃冻结浪费金额',
  `used_days`            INT           NULL     COMMENT '本次消耗区间天数（CONSUME必填且>=1）',
  `household_size`       TINYINT       NOT NULL COMMENT '发生流转时的居家用餐人数（1~10）',
  `operation_id`         VARCHAR(64)   NOT NULL COMMENT '业务操作幂等编号',
  `request_digest`       VARCHAR(64)   NULL     COMMENT '规范化请求摘要（同键异参返回409）',
  `price_snapshot`       DECIMAL(10,2) NULL     COMMENT '动作时批次价格快照',
  `warned_snapshot`      TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '动作时是否已进入预警队列快照',
  `expire_date_snapshot` DATE          NULL     COMMENT '动作时批次过期日期快照',
  `occurred_at`          DATETIME      NOT NULL COMMENT '流转发生时间',
  `created_at`           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`log_id`),
  UNIQUE KEY `uk_consumption_log_idempotent` (`user_id`, `action_type`, `operation_id`, `food_id`),
  KEY `idx_consumption_log_user_occurred` (`user_id`, `occurred_at`),
  KEY `idx_consumption_log_food_occurred` (`food_id`, `occurred_at`),
  KEY `idx_consumption_log_rate_lookup` (`user_id`, `dict_id`, `action_type`, `occurred_at`),
  KEY `idx_consumption_log_cat_occurred` (`user_id`, `category`, `occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='食材消耗与丢弃流转流水表';

-- 7. pre_entry_batch（写入模块：preentry）
CREATE TABLE IF NOT EXISTS `pre_entry_batch` (
  `id`                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '预录入批次主键编号',
  `user_id`            BIGINT        NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `source`             VARCHAR(24)   NOT NULL COMMENT 'BARCODE/PAY_BILL/GROCERY_ORDER/RECEIPT/SHOPPING_LIST',
  `source_ref`         VARCHAR(128)  NULL     COMMENT '外部批次号或导入请求标识',
  `total_amount`       DECIMAL(10,2) NULL     COMMENT '原始小票或账单总额（U5）',
  `filtered_count`     INT           NOT NULL DEFAULT 0 COMMENT '第一层防幻觉已过滤行数',
  `total_warning`      TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '第二层总额偏差超5%告警标志',
  `total_reviewed`     TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '用户是否已勾选已核对总额',
  `receipt_object_key` VARCHAR(255)  NULL     COMMENT '小票原图COS对象键（J4清理，U16）',
  `confirmed_at`       DATETIME      NULL     COMMENT '批次确认完成时间',
  `content_revision`   BIGINT        NOT NULL DEFAULT 1 COMMENT '批次编辑修订号',
  `deleted`            TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
  `created_at`         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pre_entry_batch_source_ref` (`user_id`, `source`, `source_ref`),
  KEY `idx_pre_entry_batch_user_confirmed` (`user_id`, `confirmed_at`),
  KEY `idx_pre_entry_batch_confirmed_at` (`confirmed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='预录入批次隔离表';

-- 8. pre_entry_item（写入模块：preentry）
CREATE TABLE IF NOT EXISTS `pre_entry_item` (
  `pre_id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '预录入条目主键编号',
  `user_id`          BIGINT        NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `batch_id`         BIGINT        NOT NULL COMMENT '所属预录入批次编号（逻辑FK->pre_entry_batch.id）',
  `dict_id`          BIGINT        NULL     COMMENT '命中标准字典编号（逻辑FK->food_dict_item.dict_id）',
  `shopping_item_id` BIGINT        NULL     COMMENT '来源采购清单项编号（逻辑FK->shopping_item.item_id）',
  `raw_name`         VARCHAR(128)  NOT NULL COMMENT '原始或复核后商品名称',
  `item_type`        VARCHAR(16)   NOT NULL COMMENT '分类：FOOD/NON_FOOD',
  `category`         VARCHAR(24)   NOT NULL COMMENT '品类枚举（11个品类）',
  `quantity`         DECIMAL(10,2) NOT NULL COMMENT '商品数量',
  `unit`             VARCHAR(16)   NOT NULL COMMENT '计量单位枚举',
  `price`            DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '行总价金额（元）',
  `storage_zone`     VARCHAR(16)   NULL     COMMENT '存放分区（FOOD确认必填）',
  `expire_date`      DATE          NULL     COMMENT '过期日期（FOOD确认必填）',
  `confidence`       DECIMAL(3,2)  NULL     COMMENT '模型识别置信度（0.00~1.00）',
  `process_status`   VARCHAR(24)   NOT NULL COMMENT 'REVIEW/PENDING/CONFIRMED_FOOD/CONFIRMED_NON_FOOD/DELETED',
  `deleted`          TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
  `created_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`pre_id`),
  KEY `idx_pre_entry_item_batch_status` (`batch_id`, `process_status`),
  KEY `idx_pre_entry_item_user_batch` (`user_id`, `batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='预录入候选商品条目表';

-- ============================================================================
-- 子系统三：菜谱规划与采购清单（6 张表）
-- ============================================================================

-- 9. recipe（写入模块：recipe）
CREATE TABLE IF NOT EXISTS `recipe` (
  `recipe_id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '菜谱主键编号',
  `author_id`         BIGINT       NOT NULL COMMENT '作者用户编号（逻辑FK->user_account.user_id）',
  `title`             VARCHAR(64)  NOT NULL COMMENT '菜谱标题',
  `tags`              JSON         NULL     COMMENT '菜谱广场分类标签JSON数组（U25）',
  `cook_time_minutes` INT          NULL     COMMENT '预计烹饪时长（分钟）',
  `steps`             JSON         NOT NULL COMMENT '分步烹饪做法JSON数组',
  `image_keys`        JSON         NULL     COMMENT '菜谱配图COS对象键JSON数组（最多3张，U16）',
  `servings`          TINYINT      NOT NULL DEFAULT 2 COMMENT '基准份数（U26，默认2人份）',
  `source`            VARCHAR(16)  NOT NULL COMMENT '来源：OFFICIAL/USER',
  `audit_status`      VARCHAR(16)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PENDING/PUBLISHED/REJECTED/TAKEN_DOWN',
  `is_featured`       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否首页精选',
  `reject_reason`     VARCHAR(255) NULL     COMMENT '驳回或违规下架原因（>=5字）',
  `version`           INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号（UC-12）',
  `deleted`           TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
  `created_at`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`recipe_id`),
  KEY `idx_recipe_audit_featured` (`audit_status`, `is_featured`, `recipe_id`),
  KEY `idx_recipe_author_status` (`author_id`, `audit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公开菜谱与社区投稿表';

-- 10. recipe_ingredient（写入模块：recipe）
CREATE TABLE IF NOT EXISTS `recipe_ingredient` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键编号',
  `recipe_id`       BIGINT        NOT NULL COMMENT '所属菜谱编号（逻辑FK->recipe.recipe_id）',
  `dict_id`         BIGINT        NULL     COMMENT '关联标准字典编号（逻辑FK->food_dict_item.dict_id）',
  `name`            VARCHAR(64)   NOT NULL COMMENT '食材或调料名称',
  `quantity`        DECIMAL(10,2) NULL     COMMENT '基准份数用量（为空表示适量，U26）',
  `unit`            VARCHAR(16)   NULL     COMMENT '计量单位枚举（适量时可空）',
  `main_ingredient` TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '是否主料：1主料/0调料佐料',
  `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_recipe_ingredient_recipe` (`recipe_id`),
  KEY `idx_recipe_ingredient_dict` (`dict_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜谱主料与调料配料明细表';

-- 11. freshness_tip（写入模块：recipe）
CREATE TABLE IF NOT EXISTS `freshness_tip` (
  `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键编号',
  `dict_id`    BIGINT      NULL     COMMENT '可空关联标准字典编号（U17，逻辑FK->food_dict_item.dict_id）',
  `title`      VARCHAR(64) NOT NULL COMMENT '保鲜常识标题',
  `content`    TEXT        NOT NULL COMMENT '保鲜方法与注意事项正文',
  `published`  TINYINT(1)  NOT NULL DEFAULT 1 COMMENT '发布状态：1已发布可匿名读/0草稿',
  `deleted`    TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_freshness_tip_pub_dict` (`published`, `dict_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='食材保鲜常识表（内容管理员维护）';

-- 12. shopping_item（写入模块：shopping）
CREATE TABLE IF NOT EXISTS `shopping_item` (
  `item_id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '清单项主键编号',
  `user_id`            BIGINT        NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `dict_id`            BIGINT        NULL     COMMENT '关联标准字典编号（逻辑FK->food_dict_item.dict_id）',
  `ingredient_name`    VARCHAR(64)   NOT NULL COMMENT '待购食材或调料名称',
  `quantity`           DECIMAL(10,2) NULL     COMMENT '待购数量（适量调料可空）',
  `unit`               VARCHAR(16)   NULL     COMMENT '计量单位枚举',
  `buy_status`         VARCHAR(16)   NOT NULL DEFAULT 'TO_BUY' COMMENT 'TO_BUY/BOUGHT/STOCKED/REMOVED',
  `source`             VARCHAR(16)   NOT NULL COMMENT 'MANUAL/RECIPE/MATCH_GAP/AI_PLAN（U20）',
  `ai_record_id`       BIGINT        NULL     COMMENT '来源AI记录编号（逻辑FK->ai_recipe_record.record_id）',
  `pre_entry_batch_id` BIGINT        NULL     COMMENT '转入生成的预录入批次编号（逻辑FK->pre_entry_batch.id）',
  `sync_revision`      BIGINT        NOT NULL DEFAULT 1 COMMENT '离线勾选同步修订号',
  `deleted`            TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
  `created_at`         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`item_id`),
  KEY `idx_shopping_item_user_status` (`user_id`, `buy_status`),
  KEY `idx_shopping_item_pre_batch` (`pre_entry_batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='采购清单条目表';

-- 13. shopping_item_recipe（写入模块：shopping）
CREATE TABLE IF NOT EXISTS `shopping_item_recipe` (
  `id`                    BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键编号',
  `user_id`               BIGINT        NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `shopping_item_id`      BIGINT        NOT NULL COMMENT '采购清单项编号（逻辑FK->shopping_item.item_id）',
  `recipe_id`             BIGINT        NOT NULL COMMENT '来源菜谱编号（逻辑FK->recipe.recipe_id）',
  `contribution_quantity` DECIMAL(10,2) NULL     COMMENT '该菜谱贡献数量（基本单位，适量可空）',
  `created_at`            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shopping_item_recipe` (`shopping_item_id`, `recipe_id`),
  KEY `idx_shopping_item_recipe_user_rcp` (`user_id`, `recipe_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='采购清单项与菜谱多对多贡献表';

-- 14. ai_recipe_record（写入模块：aichef）
CREATE TABLE IF NOT EXISTS `ai_recipe_record` (
  `record_id`       BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'AI配菜记录主键编号',
  `user_id`         BIGINT      NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `request_id`      VARCHAR(64) NOT NULL COMMENT '请求唯一标识（保存与重试幂等）',
  `urgent_snapshot` JSON        NOT NULL COMMENT '生成时临期食材脱敏快照JSON',
  `household_size`  TINYINT     NOT NULL COMMENT '生成时居家用餐人数（1~10）',
  `recipes_content` JSON        NOT NULL COMMENT '结构化创意菜谱（1~3道）及缺料清单JSON',
  `feedback`        VARCHAR(16) NOT NULL DEFAULT 'NONE' COMMENT 'NONE/USEFUL/UNSUITABLE',
  `deleted`         TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除标志（不影响收藏快照）',
  `created_at`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`record_id`),
  UNIQUE KEY `uk_ai_recipe_user_req` (`user_id`, `request_id`),
  KEY `idx_ai_recipe_user_created` (`user_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI智能配菜持久化历史表';

-- ============================================================================
-- 子系统四：消费损耗分析与社区（5 张表）
-- ============================================================================

-- 15. expense_record（写入模块：ledger）
CREATE TABLE IF NOT EXISTS `expense_record` (
  `expense_id`        BIGINT        NOT NULL AUTO_INCREMENT COMMENT '账单主键编号',
  `user_id`           BIGINT        NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `food_id`           BIGINT        NULL     COMMENT '关联入库食材编号（逻辑FK->food_item.food_id）',
  `pre_entry_item_id` BIGINT        NULL     COMMENT '关联预录入条目编号（逻辑FK->pre_entry_item.pre_id）',
  `source_key`        VARCHAR(128)  NOT NULL COMMENT '业务来源唯一幂等键（防重与U23补建）',
  `expense_type`      VARCHAR(16)   NOT NULL COMMENT '支出大类：FOOD/NON_FOOD',
  `category`          VARCHAR(24)   NOT NULL COMMENT '细分品类枚举（11个品类）',
  `amount`            DECIMAL(10,2) NOT NULL COMMENT '消费金额（元）',
  `purchase_date`     DATE          NOT NULL COMMENT '购买日期（支撑按日/按月汇总）',
  `deleted`           TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
  `created_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`expense_id`),
  UNIQUE KEY `uk_expense_user_source_key` (`user_id`, `source_key`),
  UNIQUE KEY `uk_expense_food_id` (`food_id`),
  UNIQUE KEY `uk_expense_pre_entry_item_id` (`pre_entry_item_id`),
  KEY `idx_expense_user_date_type` (`user_id`, `purchase_date`, `expense_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='食品与日用双轨消费账单表';

-- 16. monthly_report（写入模块：report）
CREATE TABLE IF NOT EXISTS `monthly_report` (
  `report_id`        BIGINT        NOT NULL AUTO_INCREMENT COMMENT '月报主键编号',
  `user_id`          BIGINT        NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `report_month`     CHAR(7)       NOT NULL COMMENT '统计自然月（YYYY-MM）',
  `total_cost`       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '家庭总花销',
  `food_cost`        DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '入库食品支出',
  `non_food_cost`    DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '日用非食材支出',
  `waste_cost`       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '过期浪费总金额',
  `cost_waste_rate`  DECIMAL(5,4)  NULL     COMMENT '金额浪费率（食品支出为0时为空）',
  `util_rate`        DECIMAL(5,4)  NULL     COMMENT '份数利用率（无流转时为空）',
  `timely_rate`      DECIMAL(5,4)  NULL     COMMENT '临期挽救率（无临期队列为1.0000）',
  `score`            DECIMAL(4,1)  NULL     COMMENT '居家管理综合得分（0.0~100.0）',
  `category_metrics` JSON          NULL     COMMENT '各品类支出、浪费金额与份数损耗率明细JSON',
  `archived_at`      DATETIME      NOT NULL COMMENT '月报归档固化时间',
  `created_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`report_id`),
  UNIQUE KEY `uk_monthly_report_user_month` (`user_id`, `report_month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='月度消费与损耗归档月报表';

-- 17. reduce_advice（写入模块：report）
CREATE TABLE IF NOT EXISTS `reduce_advice` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键编号',
  `user_id`          BIGINT       NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `applicable_month` CHAR(7)      NOT NULL COMMENT '建议生效自然月（YYYY-MM，仅当月生效）',
  `category`         VARCHAR(24)  NOT NULL COMMENT '超标食材品类枚举',
  `factor`           DECIMAL(3,2) NOT NULL DEFAULT 0.80 COMMENT '减量建议系数',
  `status`           VARCHAR(16)  NOT NULL DEFAULT 'SUGGESTED' COMMENT 'SUGGESTED/APPLIED/IGNORED（U22）',
  `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reduce_advice_user_month_cat` (`user_id`, `applicable_month`, `category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='月报反哺次月减量采购建议表';

-- 18. recipe_favorite（写入模块：community）
CREATE TABLE IF NOT EXISTS `recipe_favorite` (
  `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '收藏主键编号',
  `user_id`       BIGINT      NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `target_type`   VARCHAR(16) NOT NULL COMMENT '收藏对象类型：RECIPE/AI_DISH',
  `recipe_id`     BIGINT      NULL     COMMENT '公开菜谱编号（RECIPE必填，逻辑FK->recipe.recipe_id）',
  `ai_record_id`  BIGINT      NULL     COMMENT '来源AI记录编号（AI_DISH必填，逻辑FK->ai_recipe_record.record_id）',
  `dish_key`      VARCHAR(64) NULL     COMMENT 'AI方案内单道菜品标识',
  `dish_snapshot` JSON        NULL     COMMENT 'AI菜品独立内容快照JSON（U14）',
  `deleted`       TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除标志（取消收藏置1）',
  `created_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_recipe_fav_user_type_created` (`user_id`, `target_type`, `created_at`),
  KEY `idx_recipe_fav_user_recipe` (`user_id`, `recipe_id`),
  KEY `idx_recipe_fav_user_ai_dish` (`user_id`, `ai_record_id`, `dish_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公开菜谱与AI菜品统一收藏表';

-- 19. report_ticket（写入模块：community）
CREATE TABLE IF NOT EXISTS `report_ticket` (
  `ticket_id`     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '举报工单主键编号',
  `user_id`       BIGINT       NOT NULL COMMENT '举报人用户编号（逻辑FK->user_account.user_id）',
  `recipe_id`     BIGINT       NOT NULL COMMENT '被举报菜谱编号（逻辑FK->recipe.recipe_id）',
  `reason`        VARCHAR(255) NOT NULL COMMENT '举报类别与违规事实描述',
  `ticket_status` VARCHAR(16)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/UPHELD/DISMISSED',
  `handle_note`   VARCHAR(255) NULL     COMMENT '管理员处理说明（核实下架>=5字）',
  `handler_id`    BIGINT       NULL     COMMENT '处理内容管理员编号（逻辑FK->user_account.user_id）',
  `handled_at`    DATETIME     NULL     COMMENT '工单处理完成时间',
  `version`       INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号（UC-12）',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`ticket_id`),
  KEY `idx_report_ticket_status_created` (`ticket_status`, `created_at`),
  KEY `idx_report_ticket_recipe_status` (`recipe_id`, `ticket_status`),
  KEY `idx_report_ticket_user_recipe` (`user_id`, `recipe_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区违规菜谱举报工单表';

-- ============================================================================
-- 子系统五：横切与基础设施（5 张表）
-- ============================================================================

-- 20. notification（写入模块：notify）
CREATE TABLE IF NOT EXISTS `notification` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '通知主键编号',
  `user_id`      BIGINT       NOT NULL COMMENT '接收人用户编号（逻辑FK->user_account.user_id）',
  `business_key` VARCHAR(128) NOT NULL COMMENT '业务去重键（防重复调度写重复通知）',
  `title`        VARCHAR(100) NOT NULL COMMENT '通知标题',
  `content`      VARCHAR(500) NOT NULL COMMENT '通知正文',
  `read_at`      DATETIME     NULL     COMMENT '已读时间（空表示未读）',
  `deleted`      TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notification_user_biz_key` (`user_id`, `business_key`),
  KEY `idx_notification_user_read_created` (`user_id`, `read_at`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内临期预警与审核结果通知表';

-- 21. msg_subscription（写入模块：notify）
CREATE TABLE IF NOT EXISTS `msg_subscription` (
  `id`              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键编号',
  `user_id`         BIGINT      NOT NULL COMMENT '所属用户编号（逻辑FK->user_account.user_id）',
  `template_id`     VARCHAR(64) NOT NULL COMMENT '微信订阅消息模板编号',
  `open_id`         VARCHAR(64) NOT NULL COMMENT '绑定微信OpenID（由可信认证同步）',
  `remaining_count` INT         NOT NULL DEFAULT 0 COMMENT '剩余可推送授权次数（U2）',
  `reserved_count`  INT         NOT NULL DEFAULT 0 COMMENT '推送中预留次数（防并发超发）',
  `created_at`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_msg_subscription_user_tpl` (`user_id`, `template_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='微信订阅消息一次性授权次数台账表';

-- 22. push_log（写入模块：notify）
CREATE TABLE IF NOT EXISTS `push_log` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '推送日志主键编号',
  `user_id`       BIGINT       NOT NULL COMMENT '接收用户编号（逻辑FK->user_account.user_id）',
  `business_date` DATE         NOT NULL COMMENT '逻辑业务自然日（东八区）',
  `request_key`   VARCHAR(128) NOT NULL COMMENT '本次投递请求唯一标识',
  `result`        VARCHAR(16)  NOT NULL COMMENT 'SUCCESS/FAILED/NO_QUOTA',
  `attempts`      TINYINT      NOT NULL DEFAULT 1 COMMENT '尝试投递次数（最多3次）',
  `provider_code` VARCHAR(32)  NULL     COMMENT '微信上游返回错误码',
  `completed_at`  DATETIME     NULL     COMMENT '投递结束时间',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_push_log_user_date` (`user_id`, `business_date`),
  UNIQUE KEY `uk_push_log_request_key` (`request_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='每日临期微信订阅推送日志表';

-- 23. audit_log（写入模块：common；U11仅追加，应用账号仅授予INSERT与SELECT权限）
CREATE TABLE IF NOT EXISTS `audit_log` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '审计日志主键编号',
  `operator_id`  BIGINT       NULL     COMMENT '操作人用户编号（匿名登录失败可空）',
  `trace_id`     VARCHAR(64)  NOT NULL COMMENT '请求链路追踪编号',
  `action`       VARCHAR(64)  NOT NULL COMMENT '审计动作编码',
  `target`       VARCHAR(128) NOT NULL COMMENT '操作目标对象标识',
  `before_value` JSON         NULL     COMMENT '变更前脱敏快照JSON',
  `after_value`  JSON         NULL     COMMENT '变更后脱敏快照JSON',
  `result`       VARCHAR(16)  NOT NULL COMMENT '操作结果：SUCCESS/FAIL',
  `occurred_at`  DATETIME     NOT NULL COMMENT '操作发生时间',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间（仅结构对齐，运行时禁止UPDATE）',
  PRIMARY KEY (`id`),
  KEY `idx_audit_log_occurred_at` (`occurred_at`),
  KEY `idx_audit_log_operator_time` (`operator_id`, `occurred_at`),
  KEY `idx_audit_log_action_time` (`action`, `occurred_at`),
  KEY `idx_audit_log_trace_id` (`trace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='不可篡改安全与操作审计日志表';

-- 24. job_run_log（写入模块：common）
CREATE TABLE IF NOT EXISTS `job_run_log` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '任务运行记录主键编号',
  `job_key`       VARCHAR(32)  NOT NULL COMMENT '任务编码：J1/J2/J3/J4',
  `business_date` DATE         NOT NULL COMMENT '对应逻辑业务日（J3记每月1日；J2滚动更新当日摘要）',
  `status`        VARCHAR(16)  NOT NULL COMMENT '执行状态：RUNNING/SUCCESS/FAILED',
  `cursor`        VARCHAR(64)  NULL     COMMENT '主键分页批处理游标',
  `attempt`       INT          NOT NULL DEFAULT 1 COMMENT '当日累计执行或重试次数',
  `started_at`    DATETIME     NOT NULL COMMENT '任务启动时间',
  `completed_at`  DATETIME     NULL     COMMENT '任务结束时间',
  `summary`       VARCHAR(500) NULL     COMMENT '执行结果脱敏摘要',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_job_run_log_key_date` (`job_key`, `business_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='定时任务运行与重启补偿日志表';

-- ============================================================================
-- 初始化数据：U10 规定的 10 个可热配系统参数（幂等写入）
-- ============================================================================

INSERT INTO `system_config` (`config_key`, `config_value`, `value_type`, `description`) VALUES
  ('maxLoginAttempts',          '5',   'INT', '连续密码错误上限 K_max（范围：3~10）'),
  ('lockDurationMinutes',       '15',  'INT', '账号临时锁定时长 T_lock，单位分钟（范围：5~120）'),
  ('fridgeNearDays',            '3',   'INT', '冷藏与常温：接近临期阈值，单位天（范围：1~90）'),
  ('fridgeUrgentDays',          '1',   'INT', '冷藏与常温：临期阈值，单位天（范围：0~89且小于接近临期阈值）'),
  ('freezerNearDays',           '7',   'INT', '冷冻：接近临期阈值，单位天（范围：1~90）'),
  ('freezerUrgentDays',         '3',   'INT', '冷冻：临期阈值，单位天（范围：0~89且小于接近临期阈值）'),
  ('llmDailyLimit',             '10',  'INT', '大模型每日调用上限，次/人，0表示关闭（范围：0~100）'),
  ('auditRetentionDays',        '90',  'INT', '审计日志在线保留天数（范围：90~3650）'),
  ('preEntryArchiveDays',       '180', 'INT', '已确认预录入记录保留天数（范围：30~3650）'),
  ('receiptImageRetentionDays', '30',  'INT', '小票原图COS保留天数（范围：7~365）')
ON DUPLICATE KEY UPDATE
  `description` = VALUES(`description`);

-- ============================================================================
-- 运维权限基线示例（U11：应用账号对 audit_log 仅授予 INSERT 和 SELECT）
-- 部署初始化时可由 DBA/root 账号按实际密码启用：
--
-- CREATE USER IF NOT EXISTS 'freshchef_app'@'%' IDENTIFIED BY '<STRONG_PASSWORD>';
-- GRANT SELECT, INSERT, UPDATE, DELETE ON `freshchef`.* TO 'freshchef_app'@'%';
-- REVOKE UPDATE, DELETE ON `freshchef`.`audit_log` FROM 'freshchef_app'@'%';
-- GRANT SELECT, INSERT ON `freshchef`.`audit_log` TO 'freshchef_app'@'%';
-- FLUSH PRIVILEGES;
-- ============================================================================
