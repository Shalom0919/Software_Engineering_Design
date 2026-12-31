# 鲜厨管家详细设计规约

[阅读 PDF](鲜厨管家详细设计规约.pdf) · [概要设计](../03_high_level_design_specification/鲜厨管家概要设计规约.pdf) · [核对记录](../03_high_level_design_specification/核对记录.md)

## 负责人及工作范围

赵崇治负责详细设计、图源、编译与交付。桑治复核架构、模块边界与服务归属，李柏言复核数据、事务与定时任务，李泽远复核接口、对象与外部调用。封面保留原署名和日期。原 R1 至 R13 的取舍已落实到对应设计，评审过程见核对记录。

| 查找内容 | 位置 |
|---|---|
| 13 个用例范围、分层、事务、实体与类型、U24 调用方向 | 第 1、2 章。2.4 节按调用方查概要设计的 X 编号 |
| 服务功能与接口协作 | 第 3 章。3.1 节可跳转到各模块，3.2 节用同一笔采购说明库存抵扣、转入、确认和月报归集 |
| 24 个持久化实体、Mapper、17 个控制器、129 个服务声明及算法 | 第 4 章按子系统与模块查找。另列 4 个 I2 待接入方法，对应 AI-03、AI-07、COMM-07 和 COMM-09 |
| 13 个用例的边界与预期结果 | 附录 A 可按用例跳转到类和方法，实测结果另见核对记录 |
| 94 个接口与字段、数据库约束、37 个业务码 | 概要设计 3.1、6.3、7.1 节。变更先更新概要，再同步详设 |

## 文件组织

主文件为 `鲜厨管家详细设计规约.tex`。在 `sections/` 编辑各章。实体表沿用 `preamble.tex` 的 `entityfields` 格式。第 4 章由 `ch04_services.tex` 开始，后续文件依次对应冰箱、菜谱、消费与横切模块。第 2.1 节直接引用概要设计的 [子系统关系图](../03_high_level_design_specification/figures/sw_arch_subsystems.png)，构建时请保留两个规约目录的相对位置。第 4 章图源在 `plantuml/`，导出图在 `figures/`。预录入的模块时序见概要设计 2.3，方法流程见详设 4.2.2。原实现类时序图仍保留在源目录。

## 构建

在仓库根目录执行，依赖 Python 3、包含 ctex 的 XeLaTeX：

```powershell
python 04_detailed_design_specification/scripts/build.py
```

脚本连续编译三遍，检查缺字、未定义引用、重复标签和版面溢出，通过后更新本目录 PDF。过程日志保存在已忽略的 `.build/`。

修改 UML 后先重新生成图，依赖 Java、PlantUML（本次验证版本 1.2026.10）及可用 Graphviz。Windows 的该版 PlantUML 可使用其内置 Graphviz；其他环境可另装 Graphviz。将命令中的路径替换为本机 jar 路径：

```powershell
python 04_detailed_design_specification/scripts/render_diagrams.py --jar "C:/tools/plantuml.jar"
python 04_detailed_design_specification/scripts/build.py
```
