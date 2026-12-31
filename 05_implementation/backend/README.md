# 鲜厨管家后端

后端采用 Java 17、Spring Boot 3.3、MyBatis-Plus、MySQL 8.0 和 Redis 7.0。第一轮 74 个接口已接入，第二轮专属的 20 个接口仍返回 HTTP 501。路由与负责人见[实现任务清单](../实现任务清单.md)。

## 快速开始

需要 JDK 17 或更高版本（不用装 Maven，仓库自带 Maven Wrapper）。

```powershell
# 1. 跑测试（用内存库 H2，不需要 Docker、MySQL 或 Redis）
cd 05_implementation/backend
.\mvnw.cmd test

# 2. 本地依赖：MySQL（自动执行 schema.sql）、Redis、WireMock
cd ..
docker compose up -d

# 3. 启动后端（默认连 localhost 上面的 MySQL/Redis，端口 8080）
cd backend
.\mvnw.cmd spring-boot:run
```

数据库、Redis 与网关地址用环境变量覆盖（`DB_HOST`、`DB_PASSWORD`、`REDIS_HOST`、`GATEWAY_BASE_URL` 等，见 `application.yml`），密钥不要写进仓库。定时任务默认关闭，需要时设 `FRESHCHEF_JOBS_ENABLED=true`。

已有 MySQL 库若缺少 `pre_entry_batch.purchase_date`，先在对应库执行一次下列迁移。新库直接使用最新 `schema.sql`。旧版本按建批日写库存和账单，已确认批次沿用该日。未确认的账单、订单和小票应核对原单，使用 PRE-05 补填购买日并检查预填的过期日。原单日期无法从建批时间还原。

```sql
ALTER TABLE pre_entry_batch
  ADD COLUMN purchase_date DATE NULL COMMENT '全批购买日，有保留项时须在确认前补齐' AFTER source_ref;

UPDATE pre_entry_batch SET purchase_date = DATE(created_at)
WHERE purchase_date IS NULL AND (confirmed_at IS NOT NULL OR source IN ('BARCODE', 'SHOPPING_LIST'));
```

已有 MySQL 库若仍使用 `DECIMAL(5,4)` 保存金额浪费率，需在该库执行一次以下变更。新库按 schema.sql 初始化即可。

```sql
ALTER TABLE monthly_report
  MODIFY COLUMN cost_waste_rate DECIMAL(14,4) NULL COMMENT '金额浪费率（食品支出为0时为空）';
```

## 包结构

```text
cn.freshchef
├── common/                 # 所有模块都可使用；不得依赖任何业务模块
│   ├── api/                #   ApiResponse、ErrorCode（37 个业务码）、BizException、Actor、Page/PageQuery，
│   │                       #   以及端口：ActorResolver、ConfigReader、FileStore、AuditWriter、JobRunService、
│   │                       #   CommonServices（上传）、DomainEventPublisher
│   ├── domain/             #   全部枚举（Role、Category、Unit、StorageZone…）、BaseEntity、audit_log/job_run_log 实体
│   ├── event/              #   同步领域事件：DomainEvent、BatchConfirmed、RecipientBound
│   ├── web/                #   TraceIdFilter、AuthFilter、AccessInterceptor、@PermitAnonymous、@RequireRoles、全局异常处理
│   └── config/             #   Jackson（金额字符串、+08:00 时间）、MyBatis-Plus、Clock(Asia/Shanghai)
└── <模块>/                 # auth profile sysadmin inventory preentry expiry recipe shopping aichef
    │                       # ledger report community notify integration
    ├── api/                #   对外契约：服务接口 + Command/Query/View DTO（其他模块只能依赖这里）
    ├── application/        #   控制器、ServiceImpl（事务边界）、定时任务
    ├── domain/             #   实体与领域规则
    └── infrastructure/     #   Mapper（只访问本模块拥有的表）；integration 的网关适配器也在这里
```

规则由 `ArchitectureTest` 强制，违反即测试失败：

- 模块之间只能按详细设计 2.4 节（U24）的方向调用，且只能依赖对方的 `api` 包；禁止引用对方的 Mapper 与实体。
- `common` 不得依赖任何业务模块；`domain` / `api` 不得依赖 `application` / `infrastructure`。
- 一张表只有一个写入模块，见下表。

| 模块 | 负责人 | 写入表 |
|---|---|---|
| common、profile、auth、sysadmin | 赵崇治 | audit_log、job_run_log；user_profile；user_account；system_config、food_dict_item |
| ledger、inventory、expiry、notify | 李柏言 | expense_record；food_item、consumption_log；—；notification、msg_subscription、push_log |
| recipe、shopping | 桑治 | recipe、recipe_ingredient、freshness_tip；shopping_item、shopping_item_recipe |
| integration、preentry、report（及 Iteration 2 的 aichef、community） | 李泽远 | pre_entry_batch、pre_entry_item；monthly_report、reduce_advice；ai_recipe_record；recipe_favorite、report_ticket |

## 代码与规约对照

- **24 个实体 + Mapper**：字段与 `schema.sql` 逐列对应（`MapperSmokeTest` 用 H2 加载真实的 schema.sql 校验），JSON 列用 Jackson 类型处理器，`YearMonth`、`Unit` 有专用处理器。
- **15 个模块** 的公开服务共 129 个方法声明（含占位声明）。详设第 4 章另外标注 4 个“I2 待接入”方法，尚未加入 Java 接口。
- **17 个控制器** 承接 94 个接口。路由、角色与字段见概要设计 3.1 节，Java 对象及校验见详设第 3 章。
- **统一响应与异常、鉴权链路**：`traceId`、令牌 → `Actor`（`ActorResolver`，auth 负责实现）、未登录 401、无效令牌 401、角色不符 403。
- **定时任务**：`ExpiryJobs`（J1/J2/启动补偿）、`ReportJobs`（J3）、`PreEntryJobs`（J4），默认关闭。
- **进程内同步事件**：`DomainEventPublisher` 已实现（Spring 同步事件，监听失败向上传播使事务回滚）。

## 预录入与入库预估

- 账单明细的 `purchaseDate` 保存在批次上。条码与采购转入取建批日。保留项缺购买日时，先用 PRE-05 补填，再逐项复核和确认。示例见 [member-d.http](../requests/member-d.http)。
- INV-03 传 `expireDate` 可按手选日期重算预警，`suggestedExpireDate` 仍为字典建议。示例见 [member-b.http](../requests/member-b.http)。
- 本阶段保留 PRE-02、SHOP-04、AI 和 COMM 的控制器占位。详设列出第二轮方案，当前小程序尚未接入 mp04 复核页。

## 实现一个接口的步骤

1. **补 DTO**：在对应模块 `api` 包里补全请求/返回对象字段与校验。
2. **实现服务**：在 `application/<Service>Impl` 里实现方法（删掉 `throw new NotImplementedYetException`）。数据库只经本模块的 Mapper 访问；要用别的模块的能力，只调用对方 `api` 包里的服务接口（先看 U24 表是否允许）。
3. **接控制器**：控制器方法接收参数（`@Valid @RequestBody`、`@RequestParam`），用 `ActorContext.require()` 取得 `Actor`，调用服务并返回 `ApiResponse.ok(...)`。
4. **写测试**：至少覆盖正常、参数错误、越权/未登录三类；涉及库的用例放进集成测试。接口测试可继承 `src/test/.../support/WebTestBase`（H2 加载 schema.sql 与 seed.sql，会话用内存实现，不需要 Redis），用 `registerUser`、`adminToken` 取令牌；外部网关用 `@MockBean`。
5. **勾选**：在 [实现任务清单](../实现任务清单.md) 附录 A 勾上该接口。

## 约定速查

- **契约先行**：接口签名要改，先改 `api` 包并通知依赖方，再改实现；规约有误按“先改概要设计、再同步详细设计”处理。
- **时间**：一律用注入的 `Clock`（Asia/Shanghai），不要直接 `LocalDate.now()`；金额、数量用 `BigDecimal`，JSON 里以字符串输出，主键 `Long` 输出为数字。
- **枚举**：全部放在 `common.domain`，数据库按常量名存取（`Unit` 按代码值存取，如 `斤`）。
- **错误**：业务错误抛 `BizException(ErrorCode.XXX)`，错误码以概要设计 7.1 节的 37 个为准，不要自造。
- **事务**：外部 HTTP 调用放在事务之外；需要跨模块通知时发布 `DomainEvent`（同步，同事务）。
- **提交**：每个模块一个分支 `feat/<模块>`，每天把能编译、测试通过的部分合入 `main`；提交信息 `feat(<模块>): …`。
