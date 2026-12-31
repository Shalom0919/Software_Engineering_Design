# -*- coding: utf-8 -*-
"""
阶段 1C：生成全部 13 个用例的 UML 2.5 标准时序图（seq_uc01 ~ seq_uc12，含 uc11a/uc11b）
严格使用 alt / opt / loop 组合片段，杜绝互斥分支误用 par。
"""
import sys
from pathlib import Path
from playwright.sync_api import sync_playwright

sys.path.insert(0, str(Path(__file__).parent))
from uml_engines import render_sequence_diagram

BASE_DIR = Path(__file__).resolve().parent.parent
FIG_DIR = BASE_DIR / "figures"
SVG_DIR = BASE_DIR / "svg"
TMP_DIR = BASE_DIR / ".cache_html"
for _d in (FIG_DIR, SVG_DIR, TMP_DIR):
    _d.mkdir(parents=True, exist_ok=True)


def build_seq_specs():
    specs = {}

    # 1. UC-01 注册与账号登录
    specs["seq_uc01"] = {
        "width": 840,
        "height": 420,
        "lifelines": [
            ("U", "游客 / 用户", 75),
            ("UI", "小程序认证页", 230),
            ("Svc", "User & 认证服务", 415),
            ("Cfg", "SystemConfig", 595),
            ("Wx", "WechatAuthService", 755),
        ],
        "fragments": [
            {
                "kind": "alt",
                "label": "认证方式选择",
                "x0": 150, "x1": 818, "y0": 66, "y1": 334,
                "dividers": [244],
                "branch_labels": [
                    (96, "[账号密码登录 / 新用户注册]"),
                    (259, "[微信快捷登录]"),
                ],
            },
            {
                "kind": "opt",
                "label": "连续输错达 K_max 次",
                "x0": 170, "x1": 500, "y0": 192, "y1": 236,
                "dividers": [],
                "branch_labels": [],
            },
        ],
        "messages": [
            {"src": "U", "dst": "UI", "y": 116, "label": "提交账密(或注册信息)"},
            {"src": "UI", "dst": "Svc", "y": 138, "label": "login() / register()"},
            {"src": "Svc", "dst": "Cfg", "y": 160, "label": "读取 K_max / T_lock 参数"},
            {"src": "Cfg", "dst": "Svc", "y": 182, "label": "返回可配安全阈值", "kind": "ret"},
            {"src": "Svc", "dst": "UI", "y": 224, "label": "锁定 T_lock 分钟并返回倒计时", "kind": "ret"},
            {"src": "UI", "dst": "Svc", "y": 278, "label": "login() [微信快捷登录]"},
            {"src": "Svc", "dst": "Wx", "y": 300, "label": "code2Session() [超时3s]"},
            {"src": "Wx", "dst": "Svc", "y": 322, "label": "返回 OpenID (超时降级账密)", "kind": "ret"},
            {"src": "Svc", "dst": "UI", "y": 362, "label": "清零计数签发会话并写审计日志", "kind": "ret"},
            {"src": "UI", "dst": "U", "y": 390, "label": "按角色跳转首页 / 管理工作台", "kind": "ret"},
        ],
    }

    # 2. UC-02 居家人数与饮食偏好设置
    specs["seq_uc02"] = {
        "width": 740,
        "height": 320,
        "lifelines": [
            ("U", "普通注册用户", 85),
            ("UI", "偏好/快捷入口", 260),
            ("User", "RegisteredUser", 455),
            ("Shop", "ShoppingItem\n(耗速预估)", 645),
        ],
        "fragments": [
            {
                "kind": "opt",
                "label": "当前居家人数发生变化(如 4人 -> 2人)",
                "x0": 370, "x1": 715, "y0": 182, "y1": 254,
                "dividers": [],
                "branch_labels": [],
            },
        ],
        "messages": [
            {"src": "U", "dst": "UI", "y": 78, "label": "修改居家人数(1~10)/忌口/提醒时间"},
            {"src": "UI", "dst": "UI", "y": 100, "label": "校验昵称长度与人数范围", "kind": "self"},
            {"src": "UI", "dst": "User", "y": 138, "label": "updatePreference() / setHouseholdSize()"},
            {"src": "User", "dst": "User", "y": 154, "label": "敏感词过滤并持久化", "kind": "self"},
            {"src": "User", "dst": "Shop", "y": 216, "label": "按新居家人数重算待购 T_est"},
            {"src": "Shop", "dst": "User", "y": 242, "label": "返回刷新后的防过期提示", "kind": "ret"},
            {"src": "User", "dst": "UI", "y": 274, "label": "返回更新成功", "kind": "ret"},
            {"src": "UI", "dst": "U", "y": 298, "label": "提示“偏好设置已更新”", "kind": "ret"},
        ],
    }

    # 3. UC-03 账号风控、系统参数与字典管理
    specs["seq_uc03"] = {
        "width": 840,
        "height": 400,
        "lifelines": [
            ("A", "SystemAdmin\n(系统管理员)", 75),
            ("UI", "运维工作台", 230),
            ("Cfg", "SystemConfig /\nFoodDictItem", 420),
            ("User", "User 账号", 595),
            ("Log", "安全审计日志", 755),
        ],
        "fragments": [
            {
                "kind": "alt",
                "label": "管理员运维操作",
                "x0": 150, "x1": 670, "y0": 66, "y1": 244,
                "dividers": [158],
                "branch_labels": [
                    (96, "[封禁 / 解封异常账号（防自封禁）]"),
                    (173, "[修改全局参数 K_max/T_lock 或维护保质期/耗速字典]"),
                ],
            },
            {
                "kind": "opt",
                "label": "审计日志写入失败",
                "x0": 340, "x1": 815, "y0": 284, "y1": 340,
                "dividers": [],
                "branch_labels": [],
            },
        ],
        "messages": [
            {"src": "A", "dst": "UI", "y": 118, "label": "提交封禁/解封(≥5字原因)"},
            {"src": "UI", "dst": "User", "y": 142, "label": "banOrUnbanUser() [解封清零计数]"},
            {"src": "A", "dst": "UI", "y": 198, "label": "提交参数/字典修改(1~365天等)"},
            {"src": "UI", "dst": "Cfg", "y": 226, "label": "范围校验并更新库与全局参数缓存"},
            {"src": "Cfg", "dst": "Log", "y": 268, "label": "强制写入操作人/时间/变更前后值"},
            {"src": "Log", "dst": "Cfg", "y": 324, "label": "触发事务回滚撤回本次变更", "kind": "ret"},
            {"src": "Cfg", "dst": "UI", "y": 360, "label": "返回生效状态与审计记录", "kind": "ret"},
            {"src": "UI", "dst": "A", "y": 384, "label": "提示操作成功或异常未生效", "kind": "ret"},
        ],
    }

    # 4. UC-04 食材入库与消耗状态管理
    specs["seq_uc04"] = {
        "width": 760,
        "height": 420,
        "lifelines": [
            ("U", "普通注册用户", 80),
            ("Dict", "FoodDictItem /\nConsumptionLog", 265),
            ("Food", "FoodItem\n(冰箱食材)", 465),
            ("Exp", "ExpenseRecord\n(消费账单)", 660),
        ],
        "fragments": [
            {
                "kind": "alt",
                "label": "库存操作类型",
                "x0": 24, "x1": 736, "y0": 66, "y1": 394,
                "dividers": [266],
                "branch_labels": [
                    (96, "[手动入库（含居家人数耗速防过期预估）]"),
                    (281, "[已用完 / 部分扣减 / 过期丢弃核销]"),
                ],
            },
        ],
        "messages": [
            {"src": "U", "dst": "Food", "y": 116, "label": "填写食材、数量、分区与购买日，可手选过期日"},
            {"src": "Food", "dst": "Dict", "y": 138, "label": "查分区保质期和历史耗速"},
            {"src": "Dict", "dst": "Food", "y": 159, "label": "返回保质期与人均耗速", "kind": "ret"},
            {"src": "Food", "dst": "U", "y": 181, "label": "返回建议过期日，预计耗时大于剩余天数时提醒", "kind": "ret"},
            {"src": "U", "dst": "Food", "y": 204, "label": "确认入库，校验日期和数量并保存初始状态"},
            {"src": "Food", "dst": "Exp", "y": 226, "label": "[正金额] 按购买日记食品账"},
            {"src": "Food", "dst": "U", "y": 250, "label": "返回入库结果", "kind": "ret"},
            {"src": "U", "dst": "Food", "y": 304, "label": "consume() / markDiscarded()"},
            {"src": "Food", "dst": "Dict", "y": 330, "label": "recordFlow() 折算份数与浪费额"},
            {"src": "Dict", "dst": "Food", "y": 354, "label": "历史人均耗速刷新完成", "kind": "ret"},
            {"src": "Food", "dst": "U", "y": 380, "label": "更新余量或置终态停止后续提醒", "kind": "ret"},
        ],
    }

    # 5. UC-05 小票/账单智能识别与预录入管理（旗舰）
    specs["seq_uc05"] = {
        "width": 860,
        "height": 540,
        "lifelines": [
            ("U", "普通注册用户", 75),
            ("Ext", "条码账单(Mock) /\nLLMService(Iter 2)", 245),
            ("Pre", "PreEntryItem\n(预录入列表)", 435),
            ("Food", "FoodItem\n(冰箱食材)", 615),
            ("Exp", "ExpenseRecord\n(消费账单)", 775),
        ],
        "fragments": [
            {
                "kind": "alt",
                "label": "快捷采集渠道（严禁直写冰箱）",
                "x0": 24, "x1": 520, "y0": 66, "y1": 218,
                "dividers": [150],
                "branch_labels": [
                    (96, "[Iter 1: 扫码 / 无条码买菜支付账单与生鲜订单同步]"),
                    (165, "[Iter 2: 纸质购物小票拍照识别 + 三层防幻觉校验]"),
                ],
            },
            {
                "kind": "loop",
                "label": "原子事务遍历用户确认的预录入条目",
                "x0": 355, "x1": 838, "y0": 344, "y1": 496,
                "dividers": [],
                "branch_labels": [],
            },
            {
                "kind": "alt",
                "label": "食材与日用品双轨分流",
                "x0": 368, "x1": 826, "y0": 374, "y1": 484,
                "dividers": [442],
                "branch_labels": [
                    (402, "[itemType == FOOD (生鲜食材)]"),
                    (456, "[itemType == NON_FOOD (餐巾纸等日用品)]"),
                ],
            },
        ],
        "messages": [
            {"src": "U", "dst": "Ext", "y": 116, "label": "发起条码/支付或生鲜账单同步"},
            {"src": "Ext", "dst": "Pre", "y": 138, "label": "送入明细与原单日期（限时 3 s）"},
            {"src": "U", "dst": "Ext", "y": 188, "label": "recognizeReceipt() 识别小票(≤5MB)"},
            {"src": "Ext", "dst": "Pre", "y": 210, "label": "返回明细、置信度与购买日（8 s）"},
            {"src": "Pre", "dst": "Pre", "y": 237, "label": "过滤并分类，分别判断批次告警和条目标黄", "kind": "self"},
            {"src": "Pre", "dst": "U", "y": 286, "label": "展示购买日、建议过期日、分类与复核要求", "kind": "ret"},
            {"src": "U", "dst": "Pre", "y": 318, "label": "按需补填购买日、核对总额、复核条目后确认"},
            {"src": "Pre", "dst": "Food", "y": 418, "label": "按购买日与过期日入库"},
            {"src": "Food", "dst": "Exp", "y": 434, "label": "[正金额] 按购买日记食品账"},
            {"src": "Pre", "dst": "Exp", "y": 474, "label": "[正金额] 按购买日记日用账"},
            {"src": "Pre", "dst": "U", "y": 520, "label": "返回确认时间、分类条数和实际入库与账单编号", "kind": "ret"},
        ],
    }

    # 6. UC-06 临期动态状态迁移与消息提醒（旗舰）
    specs["seq_uc06"] = {
        "width": 860,
        "height": 470,
        "lifelines": [
            ("Sch", "定时任务\nJ1 与 J2", 80),
            ("Cfg", "SystemConfig", 245),
            ("Food", "FoodItem\n(冷藏/冷冻/常温)", 435),
            ("Wx", "WechatAuthService", 620),
            ("U", "普通注册用户", 775),
        ],
        "fragments": [
            {
                "kind": "loop",
                "label": "J1 按分区批量更新冷藏、冷冻、常温区在库食材",
                "x0": 30, "x1": 605, "y0": 146, "y1": 222,
                "dividers": [],
                "branch_labels": [],
            },
            {
                "kind": "alt",
                "label": "J2 仅在有红色临期项且当天未处理时提醒",
                "x0": 30, "x1": 835, "y0": 288, "y1": 424,
                "dividers": [371],
                "branch_labels": [
                    (318, "[有可用授权]"),
                    (388, "[无授权或推送失败]"),
                ],
            },
        ],
        "messages": [
            {"src": "Sch", "dst": "Sch", "y": 68, "label": "J1 每日 00:05 触发，重启后补做漏跑任务", "kind": "self"},
            {"src": "Sch", "dst": "Cfg", "y": 106, "label": "读取冷藏(3/1d)与冷冻(7/3d)阈值"},
            {"src": "Cfg", "dst": "Sch", "y": 130, "label": "返回各分区阈值", "kind": "ret"},
            {"src": "Sch", "dst": "Food", "y": 184, "label": "按当天日期重算状态和超期天数"},
            {"src": "Food", "dst": "Sch", "y": 209, "label": "返回更新条数", "kind": "ret"},
            {"src": "Sch", "dst": "Food", "y": 246, "label": "J2 每分钟查到点用户，按当天日期与阈值筛选红色项"},
            {"src": "Food", "dst": "Sch", "y": 270, "label": "返回该用户的临期食材名称", "kind": "ret"},
            {"src": "Sch", "dst": "Wx", "y": 340, "label": "按用户和日期去重，合并发送订阅消息"},
            {"src": "Wx", "dst": "U", "y": 362, "label": "成功时推送一条微信卡片"},
            {"src": "Sch", "dst": "U", "y": 409, "label": "写入站内通知并点亮首页红点"},
            {"src": "U", "dst": "Food", "y": 453, "label": "消耗或丢弃，余量归零后停止提醒"},
        ],
    }

    # 7. UC-07 按现有/临期食材匹配菜谱
    specs["seq_uc07"] = {
        "width": 740,
        "height": 340,
        "lifelines": [
            ("U", "普通注册用户", 85),
            ("Food", "FoodItem &\nRegisteredUser", 265),
            ("Rec", "Recipe 菜谱库", 460),
            ("Shop", "ShoppingItem", 645),
        ],
        "fragments": [
            {
                "kind": "opt",
                "label": "用户触发后续闭环联动",
                "x0": 30, "x1": 715, "y0": 218, "y1": 314,
                "dividers": [],
                "branch_labels": [],
            },
        ],
        "messages": [
            {"src": "U", "dst": "Food", "y": 78, "label": "打开“今晚吃什么”(可选定1~3样菜)"},
            {"src": "Food", "dst": "Rec", "y": 106, "label": "传入在库/临期食材与忌口列表"},
            {"src": "Rec", "dst": "Rec", "y": 124, "label": "剔除忌口；算命中率与临期×1.5加权分", "kind": "self"},
            {"src": "Rec", "dst": "U", "y": 168, "label": "返回排序菜谱(全命中0时放宽缺1~2料)", "kind": "ret"},
            {"src": "U", "dst": "Rec", "y": 196, "label": "点击查看菜谱详细步骤与缺料"},
            {"src": "U", "dst": "Shop", "y": 258, "label": "点击“缺失辅料一键加入采购清单”"},
            {"src": "U", "dst": "Food", "y": 294, "label": "做完点击“按菜谱扣减库存”写入流水"},
        ],
    }

    # 8. UC-08 买前选菜规划与采购清单管理（旗舰）
    specs["seq_uc08"] = {
        "width": 860,
        "height": 498,
        "lifelines": [
            ("U", "普通注册用户", 73),
            ("Rec", "Recipe\n(买前选菜)", 234),
            ("Shop", "ShoppingItem\n(采购清单)", 400),
            ("Food", "FoodItem / ConsumptionLog\n/ MonthlyReport", 596),
            ("Pre", "PreEntryItem\n(预录入)", 785),
        ],
        "fragments": [
            {
                "kind": "alt",
                "label": "采购清单生成入口",
                "x0": 24, "x1": 466, "y0": 66, "y1": 213,
                "dividers": [166],
                "branch_labels": [
                    (96, "[按菜谱添加]"),
                    (182, "[导入缺料或手动添加]"),
                ],
            },
            {
                "kind": "opt",
                "label": "已购项转入预录入并确认",
                "x0": 24, "x1": 838, "y0": 320, "y1": 480,
                "dividers": [],
                "branch_labels": [],
            },
        ],
        "messages": [
            {"src": "U", "dst": "Shop", "y": 116, "label": "选择菜谱与人数，指定只买缺料或全量生成"},
            {"src": "Shop", "dst": "Rec", "y": 137, "label": "逐道查询主料与调料"},
            {"src": "Rec", "dst": "Shop", "y": 157, "label": "返回缩放后的用量", "kind": "ret"},
            {"src": "U", "dst": "Shop", "y": 204, "label": "导入缺料或手动录入待购食材"},
            {"src": "Shop", "dst": "Food", "y": 235, "label": "按需查库存、耗速与减量建议"},
            {"src": "Food", "dst": "Shop", "y": 256, "label": "返回库存快照、耗速与建议", "kind": "ret"},
            {"src": "Shop", "dst": "Shop", "y": 267, "label": "按需抵扣副本，合并清单项", "kind": "self"},
            {"src": "Shop", "dst": "U", "y": 305, "label": "显示清单与预警，支持离线勾选", "kind": "ret"},
            {"src": "U", "dst": "Shop", "y": 356, "label": "联网同步勾选，转入已购项（SHOP-06）"},
            {"src": "Shop", "dst": "Pre", "y": 378, "label": "只建预录入批次，清单项保持已购待入库"},
            {"src": "Pre", "dst": "Shop", "y": 400, "label": "返回批次编号", "kind": "ret"},
            {"src": "Shop", "dst": "U", "y": 422, "label": "按批次编号打开预录入复核页", "kind": "ret"},
            {"src": "U", "dst": "Pre", "y": 445, "label": "补录金额、复核后确认（PRE-04），按 UC-05 分流入库与记账"},
            {"src": "Pre", "dst": "Shop", "y": 468, "label": "X10 同步事件，标记保留项为已入库，解除已删项关联"},
        ],
    }

    # 9. UC-09 AI 临期智能配菜与方案留存（Iter 2）
    specs["seq_uc09"] = {
        "width": 750,
        "height": 400,
        "lifelines": [
            ("U", "普通注册用户", 80),
            ("AI", "AIRecipeRecord", 260),
            ("Cfg", "SystemConfig", 455),
            ("LLM", "LLMService\n(Mock/API)", 640),
        ],
        "fragments": [
            {
                "kind": "alt",
                "label": "大模型接口推理结果（超时阈值 8s）",
                "x0": 24, "x1": 725, "y0": 176, "y1": 374,
                "dividers": [306],
                "branch_labels": [
                    (206, "[8s内返回合法结构化创意菜谱]"),
                    (321, "[超时 >8s 或输出非法格式]"),
                ],
            },
        ],
        "messages": [
            {"src": "U", "dst": "AI", "y": 76, "label": "勾选临期食材与最大烹饪时长"},
            {"src": "AI", "dst": "Cfg", "y": 102, "label": "getParam() 校验当日限额(默认10次)"},
            {"src": "Cfg", "dst": "AI", "y": 124, "label": "返回限额校验通过", "kind": "ret"},
            {"src": "AI", "dst": "LLM", "y": 150, "label": "generateRecipes() [脱敏食材/人数/忌口]"},
            {"src": "LLM", "dst": "AI", "y": 226, "label": "返回 1~3 道创意菜谱与缺料清单", "kind": "ret"},
            {"src": "AI", "dst": "AI", "y": 242, "label": "saveHistory() 自动持久化留存", "kind": "self"},
            {"src": "AI", "dst": "U", "y": 286, "label": "渲染方案，支持随时回看/复用/反馈", "kind": "ret"},
            {"src": "LLM", "dst": "AI", "y": 338, "label": "超时熔断或格式校验失败", "kind": "ret"},
            {"src": "AI", "dst": "U", "y": 362, "label": "自动降级调用本地规则匹配(UC-07)", "kind": "ret"},
        ],
    }

    # 10. UC-10 月度饮食消费与损耗报告（旗舰）
    specs["seq_uc10"] = {
        "width": 860,
        "height": 420,
        "lifelines": [
            ("U", "普通注册用户", 75),
            ("Exp", "ExpenseRecord\n(食品/日用账)", 245),
            ("Log", "ConsumptionLog\n(流转流水)", 435),
            ("Rep", "MonthlyReport", 610),
            ("Shop", "ShoppingItem\n(策略反哺)", 775),
        ],
        "fragments": [
            {
                "kind": "opt",
                "label": "存在品类份数损耗率 L_k > 20% 或金额浪费率 > 20%",
                "x0": 24, "x1": 838, "y0": 304, "y1": 396,
                "dividers": [],
                "branch_labels": [],
            },
        ],
        "messages": [
            {"src": "U", "dst": "Rep", "y": 78, "label": "打开月度报告(上月归档/本月实时快照)"},
            {"src": "Rep", "dst": "Exp", "y": 106, "label": "sumByMonth() 按月汇总食品与日用分账"},
            {"src": "Exp", "dst": "Rep", "y": 132, "label": "返回 C_food 与 C_nonfood", "kind": "ret"},
            {"src": "Rep", "dst": "Log", "y": 160, "label": "聚合当月消耗/过期份数与浪费额 C_waste"},
            {"src": "Log", "dst": "Rep", "y": 186, "label": "返回各品类流转与浪费统计", "kind": "ret"},
            {"src": "Rep", "dst": "Rep", "y": 204, "label": "算 C_total/P_food/W_cost 与 U/L_k/S", "kind": "self"},
            {"src": "Rep", "dst": "U", "y": 252, "label": "展示消费饼图/损耗柱图/Top3及明细下钻", "kind": "ret"},
            {"src": "U", "dst": "Rep", "y": 344, "label": "确认应用超标品类的下月减量采购建议"},
            {"src": "Rep", "dst": "Shop", "y": 376, "label": "pushReduceAdvice() [写入0.8减量策略]"},
        ],
    }

    # 11. UC-11a 浏览公开菜谱与保鲜常识
    specs["seq_uc11a"] = {
        "width": 740,
        "height": 340,
        "lifelines": [
            ("U", "游客 / 注册用户", 85),
            ("Auth", "身份权限校验", 270),
            ("Rec", "Recipe & 常识库", 465),
            ("Shop", "ShoppingItem", 645),
        ],
        "fragments": [
            {
                "kind": "alt",
                "label": "点击“按此菜谱生成买菜清单”或收藏时的权限判定",
                "x0": 24, "x1": 715, "y0": 176, "y1": 314,
                "dividers": [248],
                "branch_labels": [
                    (204, "[未登录游客]"),
                    (263, "[已登录普通注册用户]"),
                ],
            },
        ],
        "messages": [
            {"src": "U", "dst": "Rec", "y": 78, "label": "搜索菜谱 / 分类筛选 / 查食材保鲜常识"},
            {"src": "Rec", "dst": "U", "y": 108, "label": "返回已发布菜谱详情或保存技巧", "kind": "ret"},
            {"src": "U", "dst": "Auth", "y": 146, "label": "点击“按此菜谱生成买菜清单”"},
            {"src": "Auth", "dst": "U", "y": 228, "label": "拦截操作并弹窗引导登录普通账号", "kind": "ret"},
            {"src": "Auth", "dst": "Shop", "y": 284, "label": "放行并触发买前选菜拆解清单(UC-08)"},
            {"src": "Shop", "dst": "U", "y": 304, "label": "跳转采购规划页预览拆解原料", "kind": "ret"},
        ],
    }

    # 12. UC-11b 收藏与发布菜谱帖（Iter 2）
    specs["seq_uc11b"] = {
        "width": 660,
        "height": 380,
        "lifelines": [
            ("U", "RegisteredUser\n(普通注册用户)", 90),
            ("Rec", "Recipe\n(菜谱 / 收藏)", 330),
            ("Tkt", "ReportTicket\n(社区举报)", 555),
        ],
        "fragments": [
            {
                "kind": "alt",
                "label": "社区互动操作分支",
                "x0": 24, "x1": 635, "y0": 66, "y1": 356,
                "dividers": [146, 272],
                "branch_labels": [
                    (96, "[收藏 / 取消收藏菜谱]"),
                    (161, "[发布原创菜谱 / 驳回修改重提]"),
                    (287, "[举报违规 / 虚假菜谱]"),
                ],
            },
        ],
        "messages": [
            {"src": "U", "dst": "Rec", "y": 116, "label": "toggleFavorite() [更新个人收藏夹]"},
            {"src": "Rec", "dst": "U", "y": 136, "label": "更新“我的收藏”列表", "kind": "ret"},
            {"src": "U", "dst": "Rec", "y": 186, "label": "submitRecipe() [标题/步骤/≤3图]"},
            {"src": "Rec", "dst": "Rec", "y": 202, "label": "校验字段与单图≤5MB，置【待审核】", "kind": "self"},
            {"src": "Rec", "dst": "U", "y": 252, "label": "提示提交成功，等待管理员审核", "kind": "ret"},
            {"src": "U", "dst": "Tkt", "y": 312, "label": "reportRecipe() -> submitReport()"},
            {"src": "Tkt", "dst": "U", "y": 340, "label": "生成举报工单送管理员队列", "kind": "ret"},
        ],
    }

    # 13. UC-12 菜谱内容审核与举报处理（Iter 1/2）
    specs["seq_uc12"] = {
        "width": 750,
        "height": 390,
        "lifelines": [
            ("M", "ContentAdmin\n(内容管理员)", 80),
            ("Rec", "Recipe\n(公开菜谱)", 270),
            ("Tkt", "ReportTicket\n(举报工单)", 465),
            ("Msg", "站内通知服务", 650),
        ],
        "fragments": [
            {
                "kind": "alt",
                "label": "内容审查裁决（含并发乐观锁校验）",
                "x0": 24, "x1": 725, "y0": 146, "y1": 366,
                "dividers": [244],
                "branch_labels": [
                    (176, "[内容合规（官方上架/用户投稿通过/举报不实）]"),
                    (259, "[违规或虚假内容（须填写≥5字处理原因）]"),
                ],
            },
        ],
        "messages": [
            {"src": "M", "dst": "Rec", "y": 76, "label": "auditRecipe() 拉取官方/投稿菜谱(含版本号)"},
            {"src": "M", "dst": "Tkt", "y": 106, "label": "handleTicket() 拉取待处理举报工单(Iter 2)"},
            {"src": "M", "dst": "Rec", "y": 196, "label": "updateStatus() 置【已发布】/可设首页精选"},
            {"src": "M", "dst": "Tkt", "y": 224, "label": "dismissReport() 关闭不实举报工单(Iter 2)"},
            {"src": "M", "dst": "Rec", "y": 280, "label": "updateStatus() 置【已驳回】(原因≥5字)"},
            {"src": "M", "dst": "Tkt", "y": 308, "label": "handleTakedown() 核实违规下架(原因≥5字)"},
            {"src": "Tkt", "dst": "Msg", "y": 336, "label": "向原发帖人推送审核/下架结果与原因通知"},
            {"src": "Msg", "dst": "M", "y": 356, "label": "刷新待审菜谱与工单队列", "kind": "ret"},
        ],
    }

    return specs


def main():
    specs = build_seq_specs()
    rendered = []
    for name, sp in specs.items():
        svg, w, h = render_sequence_diagram(sp)
        rendered.append((name, svg, w, h))

    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page(device_scale_factor=2.4)
        for name, svg_text, w, h in rendered:
            (SVG_DIR / f"{name}.svg").write_text('<?xml version="1.0" encoding="UTF-8"?>\n' + svg_text, encoding="utf-8")
            hf = TMP_DIR / f"{name}.html"
            hf.write_text(f'<!DOCTYPE html><html><body style="margin:0;padding:0;background:#fff;">{svg_text}</body></html>', encoding="utf-8")
            page.set_viewport_size({"width": int(w), "height": int(h)})
            page.goto(hf.as_uri(), wait_until="networkidle")
            page.screenshot(path=str(FIG_DIR / f"{name}.png"), full_page=True)
        browser.close()
    print(f"Successfully rendered {len(rendered)} sequence diagram PNGs.")


if __name__ == "__main__":
    main()
