# 『鲜厨管家』软件工程课程项目文档与建模源文件

本目录为『鲜厨管家』（居家冰箱食材管理与菜谱规划微信小程序）的独立完整项目文件夹，所有 LaTeX 源码、PDF 成品、画图脚本与矢量图源文件均已采用**相对路径**自包含组织，可直接整体复制到任意新目录或新工作区使用。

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
└── 03_high_level_design_specification/        # 第三阶段：概要设计规约（编写中）
    ├── 鲜厨管家概要设计规约.tex                 # 主文件（当前为编写骨架）
    ├── 鲜厨管家概要设计规约.pdf                 # 编译后的骨架 PDF
    ├── preamble.tex                           # 公共导言区与样式
    ├── sections/                              # 按三人分工拆分的 13 个章节文件
    ├── plantuml/style.iuml                     # UML 公共样式
    ├── figures/ui/                            # 图表与界面原型输出目录
    ├── drawio/                                # 架构图与部署图源文件目录
    ├── scripts/build.py                       # 三遍编译及日志检查
    ├── checks/                                # 迁移明细与基线文件摘要
    ├── 核对记录.md                             # 基线、迁移与构建结果
    ├── 编写与构建说明.md                       # 编辑分工与构建方法
    ├── 下一阶段工作计划.md                     # T0–T6 工作顺序与验收
    └── 设计基线决策.md                         # 统一设计口径（D1–D7、U1–U30）
```

## 常用命令

下一阶段以完成《概要设计规约》为目标，工作顺序、三人分工与验收清单见 [下一阶段工作计划](03_high_level_design_specification/下一阶段工作计划.md)，设计口径见 [设计基线决策](03_high_level_design_specification/设计基线决策.md)。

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

### 3. 编译概要设计骨架

在仓库根目录执行（需 Python 3 与 XeLaTeX）：

```powershell
python 03_high_level_design_specification/scripts/build.py
```

脚本自动编译三遍并检查缺字、未定义引用和版面溢出；成功后更新概要设计目录下的 PDF。章节分工与操作方法见 [编写与构建说明](03_high_level_design_specification/编写与构建说明.md)，检查结论见 [核对记录](03_high_level_design_specification/核对记录.md)。
