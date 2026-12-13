# 成员A（赵崇治）实现计划

编制于 2026-12-10（D1）。范围与日期以 [实现任务清单](实现任务清单.md) 为准，本文件只排 A 的顺序、记依赖和待定事项。

## 1. 开工时的状态（12-10）

- 骨架可用：`./mvnw test` 13 个测试通过（本机 JDK 21）。
- A 的 23 个接口全部是 501；相关 DTO 大多是空类；`ActorResolver` 一律按未登录处理。
- 本机 Docker Desktop 未启动（联调要用 MySQL、Redis、WireMock）；默认目录里没找到微信开发者工具。

## 2. 要交付的东西

| 类别 | 内容 |
|---|---|
| 接口 23 个 | auth 9、profile 3、sysadmin 10、文件上传 1 |
| 公共能力 | 会话与 Actor、审计写入与查询、任务运行记录、参数读取、文件上传 |
| 数据 | 约 40 条食材字典、两个管理员账号（单独 SQL，compose 第二个初始化脚本） |
| 页面 | mp01、mp12、mp13、mp10；admin01～03 |
| 部署 | Nginx + 应用容器编排、受限数据库账号、每日 03:00 备份 |
| 文档 | 12-11 上午两份规约重新编译、检查、提交 |

## 3. 别人在等什么（决定先后顺序）

| 提供物 | 等它的人 | 最晚 |
|---|---|---|
| 注册、登录、令牌 → Actor | 全员联调（单元测试可先 mock `ActorResolver`） | D1 晚 |
| `DictionaryView` 字段、`match`、字典种子数据 | B（inventory）、D（preentry）、C（菜谱配料名要对得上） | 字段 D1，实现 D2 |
| `ProfileView`、`getOwned`、`findDue` | B、C | 字段 D1，实现 D2 |
| `ConfigSnapshot`、`readConfig` | B（临期阈值） | 字段 D1，实现 D2 |
| 审计写入 `appendAudit` | C（管理端） | D2 |
| 任务运行记录 | B（J1、J2）、D（J3、J4） | D2 |
| `FileStore` 接口（含删除） | D（实现 COS、J4） | D2 |

反过来 A 在等：D 的 `WechatGateway`（API-AUTH-02、07）和 COS 适配器（API-FILE-01）；B 的订阅授权接口（mp10）。对方没完成前在测试里用 mock。

## 4. 执行顺序

| 步 | 时间 | 做什么 | 怎么算完成 |
|---|---|---|---|
| 1 | D1 下午 | 公共契约：补跨模块 DTO 字段和第 5 节缺的方法，先合入 `main` | 编译、13 个测试通过，群里通知 |
| 2 | D1 晚 | 会话与 `AuthActorResolver`、审计写入、`readConfig`（先读库）、API-AUTH-01、03、04、09、管理员种子账号 | 注册 → 登录 → 带令牌调一个受保护接口 |
| 3 | D2 上午 | 清规约残留（第 5 节），重新编译两份规约并提交 | 两个 `build.py` 通过，抽查改动页 |
| 4 | D2 | profile 全部；sysadmin 字典（SYS-06～09）、`match`、字典种子；参数（SYS-03～05，含缓存）；任务运行记录 | B、C、D 能调到真实实现 |
| 5 | D2 晚 | AUTH-02、05～08；SYS-01、02、10；API-FILE-01 | 23 个接口附录 A 全部勾选 |
| 6 | D2～D3 | 前端工程公共部分（请求封装、令牌、错误提示），mp01、mp12、mp13、mp10 | 开发者工具里走通登录和改偏好 |
| 7 | D3 | 部署编排与备份脚本 | 部署环境能登录（D3 里程碑） |
| 8 | D3～D4 | admin01、admin02，最后 admin03 | D4 晚冻结前联调完 |
| — | D5～D6 | 部署环境回归、配合压测、修缺陷 | |

P0 链路里属于 A 的只有 API-AUTH-01、03 和种子数据，第 2、4 步做完就不会卡住别人。D3 晚落后时按任务清单 7.2 砍项：admin03 页面最先砍。

每个接口的完成标准：正常、参数错误、越权/未登录三类测试 + 附录 A 勾选 + 一条请求示例。每个模块一个分支 `feat/<模块>`，每天 21:00 前合入 `main`。

## 5. 动手前要处理的规约问题

### 5.1 删机制时漏掉的文字（建议第 3 步一并删）

会话版本号 12-10 已删，下列位置还在：

- 概要设计 `ch03_interfaces.tex` 第 168、231、338、1613 行
- 概要设计 `ch04_2_miniapp.tex` 第 100 行
- 概要设计 `ch06_database.tex` 第 171 行（会话版本号）、第 434 行（离线勾选同步版本号）
- 详细设计 `ch04_services.tex` 第 309 行，对应 `ActorResolver.java` 注释
- 原型 `prototype/screens/Security.js` 第 53 行，打包网页与 `mp13_security.png` 里也有这句，要重新出图

其中第 168 行还写着“触发锁定时吊销全部令牌”，与概要设计 2.4、详细设计 6.1 相反；《核对记录》F3 已定为**锁定不吊销已有会话**，按这个实现。

### 5.2 接口要求了、服务契约里没有的方法

| 缺什么 | 谁需要 | 建议 |
|---|---|---|
| auth 的账号分页查询 | API-SYS-01（“经 auth 只读查询”） | `AuthService` 加一个方法 |
| common 的审计查询 | API-SYS-10 | `AuditWriter` 加一个方法 |
| 任务结束时记成功或失败 | J1～J4（只有 `beginJob`） | `JobRunService` 加一个方法 |
| 删除对象、取临时访问地址 | J4、API-FILE-01 返回的 `url` | `FileStore` 加删除；地址随 `put` 返回 |

前三项和删除对象共 4 个方法，服务方法数从 119 变为 123。要先写进详细设计第 4 章，再同步任务清单、两个 README 和 course-scale 技能里的数字。

### 5.3 实现时注意

- API-AUTH-04 要求令牌失效时仍返回成功，但 `AuthFilter` 会先把无效令牌拦成 401，需要对退出路径单独放行。
- 测试不依赖 Redis（本仓库约定）：会话读写收在一个具体类里，测试中 mock，不另建接口。
- `AccessInterceptor` 的 TODO 写路径与角色不符返回 20009，但错误码表里 20009 只用于登录接口，管理端越权是 22001。现有 `@RequireRoles` 已返回 22001，建议不加前缀判断。

## 6. 前端联调（12-13）

本机使用 Node.js 24。先按 [后端说明](backend/README.md) 启动本地依赖和 8080 服务。以下命令均从 `05_implementation/` 开始。

### 小程序

在 `miniprogram/` 执行 `npm ci` 和 `npm run typecheck`。微信开发者工具导入该目录，执行“工具 → 构建 npm”，再编译。仅在本机调试时开启“不校验合法域名”。账号密码注册后可以跳过引导，切到“我的”验证偏好、人数、账号安全和退出登录。

- 原生 TypeScript + Vant Weapp。页面在 `src/pages/mp编号`，mp02、05、08、09、11 仅有导航占位，交由 B、C、D 替换。个人头像只保存在本机，按用户编号区分。
- [api.ts](miniprogram/src/api.ts) 统一处理请求、令牌和登录失效。调用 `request('/profile/household-size', 'PATCH', { householdSize: 3 })` 时，小程序以 POST 携带 `?_method=PATCH`，Spring 仅在此路径还原 PATCH。其他客户端直接使用 PATCH。
- 本地使用游客 AppID 和 WireMock。真机联调需配置正式 AppID、HTTPS 域名、微信网关和有效订阅模板。模拟环境按临时登录码生成 OpenID，不能验证同一微信跨次登录。授权登记和实际推送需分开验证，推送由 B 接入。
- 偏好页已校验昵称和忌口的长度、空白、尖括号及标签数量，团队敏感词表尚未确定。

### 管理工作台

在 `admin/` 执行 `npm ci` 和 `npm run dev`，打开 Vite 显示的地址。使用 [种子账号](seed.sql) 中的 `sysadmin` 验证账号筛选、封禁与解封、参数阈值、字典维护和审计查询。内容管理员只显示独立菜单，admin04 待 C 接入。执行 `npm run build` 做类型检查和生产构建，部署见 [Nginx 编排说明](deploy/README.md)。
