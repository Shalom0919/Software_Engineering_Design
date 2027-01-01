# 『鲜厨管家』软件工程课程项目文档与建模源文件

本目录为『鲜厨管家』（居家冰箱食材管理与菜谱规划微信小程序）的独立完整项目文件夹，所有 LaTeX 源码、PDF 成品、画图脚本与矢量图源文件均已采用**相对路径**自包含组织，可直接整体复制到任意新目录或新工作区使用。

## 给组员的提示：保持课程项目规模

这是课程项目，不是生产系统，请不要过度设计。我们已把约束写成 AI 助手技能 [`.agents/skills/course-scale/SKILL.md`](.agents/skills/course-scale/SKILL.md)（同一份副本在 `.claude/skills/course-scale/`），使用 Claude Code、Codex 等助手时会自动读取。要点：

- 先问：课程要求或基线有没有明确要求？不做会不会断核心演示？往届课程项目有没有这种粒度？都没有就不加。
- 不做分布式、多实例、消息队列、审计哈希链、可切换的多层抽象，也不新增比规约更细的规则、枚举和业务码。
- 写代码以规约为准，按 `05_implementation/实现任务清单.md` 的优先级做；落后时按清单里的顺序砍，不要加机制。
- 评审与改文档先找矛盾和遗漏，优先删减与简化，不要为“完整”再加章节。

用助手写代码时的行为规则（不建单一用途的抽象、不加没要求的功能、只改该改的地方、模块之间只走 `api` 包、完成前必须跑测试）写在根目录 [AGENTS.md](AGENTS.md)。Codex 等助手直接读取它，Claude Code 经 [CLAUDE.md](CLAUDE.md) 引入。

自己写提示词或让助手干活时，也请带上这些约束。

## 用 Issue 跟踪任务

[新建 Issue](https://github.com/Shalom0919/Software_Engineering_Design/issues/new/choose) · [待认领](https://github.com/Shalom0919/Software_Engineering_Design/issues?q=is%3Aissue+is%3Aopen+no%3Aassignee) · [我的任务](https://github.com/Shalom0919/Software_Engineering_Design/issues?q=is%3Aissue+is%3Aopen+assignee%3A%40me) · [待评审 PR](https://github.com/Shalom0919/Software_Engineering_Design/pulls?q=is%3Apr+is%3Aopen+review%3Arequired)

1. 先搜已有 Issue。按[实现任务清单](05_implementation/实现任务清单.md)第 7 节确定分工和优先级，选用开发任务、缺陷报告或接口确认表单。每条开发任务写清验收标准，认领时设置 Assignee。
2. 在 `feat/<模块>` 分支开发。遇到跨模块依赖，在任务里引用接口确认 Issue，请提供方在该 Issue 下记录结论。
3. 向 `main` 提交 PR，填写验证结果。部分完成写 `Refs #编号`，保留待办。全部验收通过写 `Closes #编号`，合并后自动关闭对应 Issue。

## 设计阶段分工

截止日期：
**2026-12-11（周五）**，两份规约一并交付；
**2026-12-15（周二）**（原定 12-20，2026-12-09 提前），在原型基础上尽可能实现项目，完成coding和答辩文档；任务拆分、分工与日程见 [实现任务清单](05_implementation/实现任务清单.md)。

| 交付物 | 负责人 | 工作范围 |
|---|---|---|
| 概要设计规约 | 桑治、李泽远、李柏言 | 按既有章节分工完成架构、接口、界面、数据库与运行机制设计 |
| 详细设计规约 | **赵崇治** | 负责规约第 1～4 章与附录 A、实现级 UML 图、主文件整合、构建检查及 PDF 交付；桑治、李泽远、李柏言分章评审 |

赵崇治负责将概要设计细化为实体类型、数据访问与服务方法、控制器与 DTO、关键算法、事务与并发、异常恢复及验证方案，并与概要设计负责人核对接口、字段和模块边界。详细任务与交付范围见 [详细设计分工](04_detailed_design_specification/README.md#负责人及工作范围)。

## 目录结构

```text
Software_Engineering_Design/
├── README.md                                  # 本说明文件
├── 01_requirement_specification/              # 第一阶段：需求规约（SRS）
│   ├── 鲜厨管家需求规约.tex                     # LaTeX 源码
│   ├── 鲜厨管家需求规约.pdf                     # 成品 PDF
│   ├── 鲜厨管家7分钟汇报讲稿.md                 # 课堂汇报讲稿
│   ├── figures/                               # 6 张高清用例图 PNG
│   ├── drawio/                                # 6 份 Draw.io 可编辑源文件（.drawio）
│   ├── plantuml/                              # 6 份 PlantUML 源码（.puml）
│   ├── svg/                                   # 6 份纯矢量 SVG 源文件（.svg）
│   └── scripts/
│       └── build_drawio_uml.py                # 用例图生成脚本（输出 PNG / Draw.io / PUML / SVG）
├── 02_requirement_analysis_specification/     # 第二阶段：需求分析规约
│   ├── 鲜厨管家需求分析规约.tex                 # LaTeX 源码
│   ├── 鲜厨管家需求分析规约.pdf                 # 成品 PDF
│   ├── figures/                               # 47 张高清 UML 图 PNG
│   ├── svg/                                   # 47 份纯矢量 SVG 源文件（可直接用 Draw.io / 浏览器打开）
│   └── scripts/
│       ├── uml_engines.py                     # UML 2.5 绘图渲染引擎
│       ├── gen_uml_classes.py                 # Iteration 1 & 2 标准 UML 2.5 分析类图源码
│       ├── gen_analysis_figs_1.py             # 系统总体活动图 + 5 张核心生命周期状态图源码
│       ├── gen_analysis_figs_2.py             # 13 个用例活动图 + 13 张泳道图源码（共 26 张）
│       ├── gen_analysis_figs_3.py             # 13 个用例 UML 2.5 标准时序图源码（共 13 张）
│       └── inspect_analysis_pdf.py            # PDF 页数、目录书签与版面密度巡检脚本
├── 03_high_level_design_specification/        # 第三阶段：概要设计规约（正式版，2026-12-11）
│   ├── 鲜厨管家概要设计规约.tex                 # 主文件（封面四人署名，不设修订历史表）
│   ├── 鲜厨管家概要设计规约.pdf                 # 最新编译合稿 PDF
│   ├── preamble.tex                           # 公共导言区与样式
│   ├── sections/                              # 按三人分工拆分的 13 个章节文件（第 1～7 章均已成稿）
│   ├── plantuml/                              # 4 张设计类图、4 张关键时序图、3 张 ER 图源及 style.iuml
│   ├── figures/ui/                            # 界面原型 PNG（小程序 15 页 375×812 + 管理工作台 5 页 1440×900）
│   ├── prototype/                             # 可点击小程序原型（15 页 JS/CSS 及打包后的离线网页）+ 管理台 HTML
│   ├── drawio/                                # 架构图、部署图与导航图 Draw.io 源文件
│   ├── sql/schema.sql                         # MySQL 8.0 24 张表建表与 U10 初始化脚本
│   ├── scripts/build.py                       # 三遍编译及日志检查
│   ├── scripts/build_prototype.py             # 打包 15 页离线原型网页、导出每页 2x PNG（支持 Playwright / Chrome）
│   ├── scripts/build_admin_prototypes.py      # 管理工作台 5 页原型 PNG（1440×900）
│   ├── scripts/build_er_diagrams.py           # 3 张 ER 图 PNG
│   ├── 核对记录.md                             # 基线核对、交叉评审与 12-10 规模收敛记录
│   ├── 编写与构建说明.md                       # 编辑分工与构建方法
│   └── 设计基线决策.md                         # 统一设计口径（D1–D7、U1–U30）
├── 04_detailed_design_specification/          # 第四阶段：详细设计规约（正式版，2026-12-11）
│   ├── 鲜厨管家详细设计规约.tex / .pdf         # 主文档与编译成品
│   ├── sections/                              # 4 章正文与用例验证附录
│   ├── plantuml/、figures/                     # 分层、类协作与方法流程图源及 PNG
│   ├── scripts/                               # 编译与图表生成脚本
│   └── README.md                              # 编写状态、构建方法与评审重点
└── 05_implementation/                         # 第五阶段：实现任务清单（分工与日程已定，截止 2026-12-15）
    ├── 实现任务清单.md                         # 按波次与模块拆分的 94 个接口、页面、日程与分工
    ├── backend/                               # Spring Boot 模块化单体（第一轮 74 个接口，第二轮 20 个占位）
    │   └── README.md                          # 快速开始、包结构、分层规则与实现步骤
    ├── docker-compose.yml                     # 本地依赖：MySQL（自动建表）、Redis、WireMock
    └── wiremock/                              # 外部网关 Mock 夹具
```

## 常用命令

2026 年 12 月 30 日已按课堂复核结果同步需求分析、概要和详细设计。概要设计 3.1.2 节按控制器索引 94 个接口，3.1.3 至 3.1.7 节合列路由、参数与返回值，3.1.8 节说明字段格式与条件约束，6.3 节列出 24 张表，7.1 节统一维护 37 个业务码。详细设计第 3 章说明服务如何协作，第 4 章按子系统列出实体、Mapper、控制器及 129 个已有服务方法声明和 4 个第二轮设计方法。验证结论见[核对记录](03_high_level_design_specification/核对记录.md)，规则依据见[设计基线决策](03_high_level_design_specification/设计基线决策.md)。

### 1. 重新生成图表（需 Python + Playwright Chromium）
```powershell
# 重新生成《需求规约》6 张用例图（同步更新 figures/、drawio/、plantuml/、svg/）
python 01_requirement_specification/scripts/build_drawio_uml.py

# 重新生成《需求分析规约》全部 47 张 UML 图（同步更新 figures/ 与 svg/）
python 02_requirement_analysis_specification/scripts/gen_uml_classes.py
python 02_requirement_analysis_specification/scripts/gen_analysis_figs_1.py
python 02_requirement_analysis_specification/scripts/gen_analysis_figs_2.py
python 02_requirement_analysis_specification/scripts/gen_analysis_figs_3.py
```

### 2. 重新编译 PDF（需 XeLaTeX）
连续编译三遍，目录、交叉引用和总页数才会稳定。

```powershell
# 编译《需求规约》
cd 01_requirement_specification
xelatex 鲜厨管家需求规约.tex
xelatex 鲜厨管家需求规约.tex
xelatex 鲜厨管家需求规约.tex

# 编译《需求分析规约》
cd ../02_requirement_analysis_specification
xelatex 鲜厨管家需求分析规约.tex
xelatex 鲜厨管家需求分析规约.tex
xelatex 鲜厨管家需求分析规约.tex
```

### 3. 编译概要设计规约

在仓库根目录执行（需 Python 3 与 XeLaTeX）：

```powershell
python 03_high_level_design_specification/scripts/build.py
```

脚本自动编译三遍并检查缺字、未定义引用和版面溢出；成功后更新概要设计目录下的 PDF。

修改 `prototype/screens/` 下的原型页面后，重新打包离线网页并导出每页 PNG（需 Playwright Chromium）：

```powershell
python 03_high_level_design_specification/scripts/build_prototype.py --png
```

章节分工与操作方法见 [编写与构建说明](03_high_level_design_specification/编写与构建说明.md)，检查结论见 [核对记录](03_high_level_design_specification/核对记录.md)。

### 4. 编译详细设计规约

```powershell
python 04_detailed_design_specification/scripts/build.py
```

第 4 章按 15 个模块组织服务方法。标注“I2 待接入”的 4 个方法仅用于设计。评审结论见[详细设计说明](04_detailed_design_specification/README.md)和[核对记录](03_high_level_design_specification/核对记录.md)。
