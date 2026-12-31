# -*- coding: utf-8 -*-
"""
阶段 1B：生成全部 13 个用例的活动图 + 泳道图（共 26 张高分 PNG）
- 紧凑并排组（8 个用例）：UC-01, UC-02, UC-03, UC-07, UC-09, UC-11a, UC-11b, UC-12
- 全宽重点组（5 个用例）：UC-04, UC-05, UC-06, UC-08, UC-10
"""
import sys
from pathlib import Path
from playwright.sync_api import sync_playwright

sys.path.insert(0, str(Path(__file__).parent))
from uml_engines import render_activity_or_swimlane

BASE_DIR = Path(__file__).resolve().parent.parent
FIG_DIR = BASE_DIR / "figures"
SVG_DIR = BASE_DIR / "svg"
TMP_DIR = BASE_DIR / ".cache_html"
for _d in (FIG_DIR, SVG_DIR, TMP_DIR):
    _d.mkdir(parents=True, exist_ok=True)


def build_specs():
    specs = {}

    # ==========================================================
    # UC-01 注册与账号登录（并排）
    # ==========================================================
    specs["act_uc01"] = {
        "width": 390,
        "nodes": [
            {"id": "s", "kind": "start", "x": 195, "y": 22},
            {"id": "n1", "kind": "action", "x": 195, "y": 64, "w": 180, "h": 30, "text": "打开登录/注册页并选认证方式"},
            {"id": "d1", "kind": "decision", "x": 195, "y": 110},
            {"id": "n2a", "kind": "action", "x": 96, "y": 162, "w": 152, "h": 34, "text": "输入用户名/密码\n(或新用户校验建号)"},
            {"id": "n2b", "kind": "action", "x": 294, "y": 162, "w": 152, "h": 34, "text": "微信一键登录\n调用微信认证接口"},
            {"id": "n3", "kind": "action", "x": 195, "y": 224, "w": 244, "h": 34, "text": "校验封禁态及参数化锁定\n(连续错 K_max 次锁 T_lock 分)"},
            {"id": "d2", "kind": "decision", "x": 195, "y": 274},
            {"id": "n4a", "kind": "action", "x": 92, "y": 324, "w": 144, "h": 34, "text": "失败计数+1或触发锁定\n返回倒计时/降级提示"},
            {"id": "n4b", "kind": "action", "x": 286, "y": 324, "w": 166, "h": 34, "text": "清零计数签发登录会话\n写审计日志按角色跳转"},
            {"id": "e", "kind": "end", "x": 195, "y": 382},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "d1"},
            {"src": "d1", "dst": "n2a", "label": "账密/注册", "src_side": "left", "dst_side": "top", "points": [(96, 110)], "lx": 135, "ly": 104},
            {"src": "d1", "dst": "n2b", "label": "微信快捷", "src_side": "right", "dst_side": "top", "points": [(294, 110)], "lx": 255, "ly": 104},
            {"src": "n2a", "dst": "n3", "src_side": "bottom", "dst_side": "top", "d_off": -60, "points": [(96, 193), (135, 193)]},
            {"src": "n2b", "dst": "n3", "src_side": "bottom", "dst_side": "top", "d_off": 60, "points": [(294, 193), (255, 193)]},
            {"src": "n3", "dst": "d2"},
            {"src": "d2", "dst": "n4a", "label": "失败/超时", "src_side": "left", "dst_side": "top", "points": [(92, 274)], "lx": 135, "ly": 268},
            {"src": "d2", "dst": "n4b", "label": "校验通过", "src_side": "right", "dst_side": "top", "points": [(286, 274)], "lx": 248, "ly": 268},
            {"src": "n4a", "dst": "e", "src_side": "bottom", "dst_side": "left", "points": [(92, 382)]},
            {"src": "n4b", "dst": "e", "src_side": "bottom", "dst_side": "right", "points": [(286, 382)]},
        ],
    }
    specs["swim_uc01"] = {
        "lanes": [("游客 / 用户", 14, 152), ("User & SystemConfig", 152, 316), ("WechatAuthService", 316, 456)],
        "nodes": [
            {"id": "s", "kind": "start", "x": 83, "y": 68},
            {"id": "n1", "kind": "action", "x": 83, "y": 114, "w": 118, "h": 34, "text": "提交账密注册/登录\n或点击微信快捷登录"},
            {"id": "d1", "kind": "decision", "x": 234, "y": 114},
            {"id": "n2", "kind": "action", "x": 386, "y": 114, "w": 120, "h": 34, "text": "code2Session 换取\nOpenID(超时3s降级)"},
            {"id": "n3", "kind": "action", "x": 234, "y": 182, "w": 144, "h": 36, "text": "读取 K_max/T_lock 参数\n校验账号状态与密码哈希"},
            {"id": "d2", "kind": "decision", "x": 234, "y": 238},
            {"id": "n4", "kind": "action", "x": 234, "y": 292, "w": 144, "h": 34, "text": "清零计数签发 Token\n写入登录安全审计日志"},
            {"id": "n5", "kind": "action", "x": 83, "y": 238, "w": 118, "h": 34, "text": "展示剩余次数/锁定\n倒计时或封禁提示"},
            {"id": "n6", "kind": "action", "x": 83, "y": 346, "w": 118, "h": 32, "text": "按角色进入工作台/首页"},
            {"id": "e", "kind": "end", "x": 83, "y": 394},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "d1", "src_side": "right", "dst_side": "left"},
            {"src": "d1", "dst": "n2", "label": "微信", "src_side": "right", "dst_side": "left", "lx": 284, "ly": 106},
            {"src": "n2", "dst": "n3", "src_side": "bottom", "dst_side": "right", "points": [(386, 182)]},
            {"src": "d1", "dst": "n3", "label": "账密", "src_side": "bottom", "dst_side": "top", "lx": 212, "ly": 148},
            {"src": "n3", "dst": "d2"},
            {"src": "d2", "dst": "n5", "label": "拒绝", "src_side": "left", "dst_side": "right", "lx": 182, "ly": 231},
            {"src": "d2", "dst": "n4", "label": "通过", "src_side": "bottom", "dst_side": "top", "lx": 252, "ly": 265},
            {"src": "n4", "dst": "n6", "src_side": "bottom", "dst_side": "right", "points": [(234, 346)]},
            {"src": "n5", "dst": "e", "src_side": "left", "dst_side": "left", "points": [(19, 238), (19, 394)]},
            {"src": "n6", "dst": "e"},
        ],
    }

    # ==========================================================
    # UC-02 居家人数与饮食偏好设置（并排）
    # ==========================================================
    specs["act_uc02"] = {
        "width": 360,
        "nodes": [
            {"id": "s", "kind": "start", "x": 180, "y": 22},
            {"id": "n1", "kind": "action", "x": 180, "y": 66, "w": 220, "h": 34, "text": "进入偏好设置页或点击顶部\n当前居家人数快捷胶囊"},
            {"id": "n2", "kind": "action", "x": 180, "y": 124, "w": 236, "h": 36, "text": "修改居家人数(1~10)、昵称、\n忌口/过敏原标签与每日提醒时间"},
            {"id": "d1", "kind": "decision", "x": 180, "y": 180},
            {"id": "n3a", "kind": "action", "x": 92, "y": 236, "w": 142, "h": 34, "text": "范围越界或含敏感词\n标红提示拦截保存"},
            {"id": "n3b", "kind": "action", "x": 268, "y": 236, "w": 148, "h": 34, "text": "持久化写入 RegisteredUser\n保存最新偏好配置"},
            {"id": "n4", "kind": "action", "x": 268, "y": 298, "w": 154, "h": 34, "text": "即时刷新采购/入库耗速\n预估 T_est 与菜谱过滤"},
            {"id": "e", "kind": "end", "x": 180, "y": 356},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2"},
            {"src": "n2", "dst": "d1"},
            {"src": "d1", "dst": "n3a", "label": "校验失败", "src_side": "left", "dst_side": "top", "points": [(92, 180)], "lx": 126, "ly": 173},
            {"src": "d1", "dst": "n3b", "label": "合法", "src_side": "right", "dst_side": "top", "points": [(268, 180)], "lx": 236, "ly": 173},
            {"src": "n3b", "dst": "n4"},
            {"src": "n3a", "dst": "e", "src_side": "bottom", "dst_side": "left", "points": [(92, 356)]},
            {"src": "n4", "dst": "e", "src_side": "bottom", "dst_side": "right", "points": [(268, 356)]},
        ],
    }
    specs["swim_uc02"] = {
        "lanes": [("普通注册用户", 14, 150), ("小程序交互视图", 150, 298), ("RegisteredUser & 耗速策略", 298, 446)],
        "nodes": [
            {"id": "s", "kind": "start", "x": 82, "y": 68},
            {"id": "n1", "kind": "action", "x": 82, "y": 116, "w": 118, "h": 34, "text": "调整居家人数(如4->2)\n勾选忌口/提醒时间"},
            {"id": "n2", "kind": "action", "x": 224, "y": 116, "w": 124, "h": 34, "text": "前端校验昵称长度、\n人数1~10与非空项"},
            {"id": "d1", "kind": "decision", "x": 224, "y": 176},
            {"id": "n3", "kind": "action", "x": 372, "y": 176, "w": 128, "h": 36, "text": "校验自定义忌口敏感词\n更新 RegisteredUser 偏好"},
            {"id": "n4", "kind": "action", "x": 372, "y": 244, "w": 128, "h": 36, "text": "按新居家人数重算\n待购食材预计耗尽天数"},
            {"id": "n5", "kind": "action", "x": 224, "y": 244, "w": 124, "h": 34, "text": "回显“偏好已更新”\n或保留草稿提示重试"},
            {"id": "n6", "kind": "action", "x": 82, "y": 304, "w": 118, "h": 32, "text": "查看刷新后的预警状态"},
            {"id": "e", "kind": "end", "x": 82, "y": 354},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "d1"},
            {"src": "d1", "dst": "n5", "label": "非法", "src_side": "bottom", "dst_side": "top", "lx": 204, "ly": 208},
            {"src": "d1", "dst": "n3", "label": "合法", "src_side": "right", "dst_side": "left", "lx": 274, "ly": 168},
            {"src": "n3", "dst": "n4"},
            {"src": "n4", "dst": "n5", "src_side": "left", "dst_side": "right"},
            {"src": "n5", "dst": "n6", "src_side": "bottom", "dst_side": "right", "points": [(224, 304)]},
            {"src": "n6", "dst": "e"},
        ],
    }

    # ==========================================================
    # UC-03 账号风控、系统参数与字典管理（并排）
    # ==========================================================
    specs["act_uc03"] = {
        "width": 396,
        "nodes": [
            {"id": "s", "kind": "start", "x": 198, "y": 22},
            {"id": "n1", "kind": "action", "x": 198, "y": 64, "w": 180, "h": 30, "text": "系统管理员进入运维工作台"},
            {"id": "d1", "kind": "decision", "x": 198, "y": 112},
            {"id": "n2a", "kind": "action", "x": 74, "y": 170, "w": 116, "h": 38, "text": "封禁/解封账号\n(填≥5字原因)"},
            {"id": "n2b", "kind": "action", "x": 198, "y": 170, "w": 116, "h": 38, "text": "维护系统参数\nK_max/T_lock等"},
            {"id": "n2c", "kind": "action", "x": 322, "y": 170, "w": 116, "h": 38, "text": "维护保质期与\n日耗速字典"},
            {"id": "d2", "kind": "decision", "x": 198, "y": 236},
            {"id": "n3a", "kind": "action", "x": 92, "y": 292, "w": 146, "h": 36, "text": "拦截自封禁或阈值越界\n提示修正"},
            {"id": "n3b", "kind": "action", "x": 292, "y": 292, "w": 168, "h": 36, "text": "更新数据库并刷新缓存\n强制写审计日志(失败回滚)"},
            {"id": "e", "kind": "end", "x": 198, "y": 358},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "d1"},
            {"src": "d1", "dst": "n2a", "label": "风控", "src_side": "left", "dst_side": "top", "points": [(74, 112)], "lx": 124, "ly": 105},
            {"src": "d1", "dst": "n2b", "label": "参数", "src_side": "bottom", "dst_side": "top", "lx": 216, "ly": 138},
            {"src": "d1", "dst": "n2c", "label": "字典", "src_side": "right", "dst_side": "top", "points": [(322, 112)], "lx": 272, "ly": 105},
            {"src": "n2a", "dst": "d2", "src_side": "bottom", "dst_side": "left", "points": [(74, 212), (170, 212), (170, 236)]},
            {"src": "n2b", "dst": "d2"},
            {"src": "n2c", "dst": "d2", "src_side": "bottom", "dst_side": "right", "points": [(322, 212), (226, 212), (226, 236)]},
            {"src": "d2", "dst": "n3a", "label": "越界", "src_side": "left", "dst_side": "top", "points": [(92, 236)], "lx": 136, "ly": 229},
            {"src": "d2", "dst": "n3b", "label": "合规", "src_side": "right", "dst_side": "top", "points": [(292, 236)], "lx": 252, "ly": 229},
            {"src": "n3a", "dst": "e", "src_side": "bottom", "dst_side": "left", "points": [(92, 358)]},
            {"src": "n3b", "dst": "e", "src_side": "bottom", "dst_side": "right", "points": [(292, 358)]},
        ],
    }
    specs["swim_uc03"] = {
        "lanes": [("SystemAdmin\n(系统管理员)", 14, 146), ("SystemConfig /\nFoodDictItem", 146, 314), ("User 账号 &\n审计日志", 314, 466)],
        "nodes": [
            {"id": "s", "kind": "start", "x": 80, "y": 66},
            {"id": "n1", "kind": "action", "x": 80, "y": 114, "w": 114, "h": 36, "text": "提交封禁/参数修改\n或保质期字典变更"},
            {"id": "n2", "kind": "action", "x": 230, "y": 114, "w": 146, "h": 36, "text": "校验参数区间(1~365天/\nK_max/T_lock)与防自封禁"},
            {"id": "d1", "kind": "decision", "x": 230, "y": 176},
            {"id": "n3", "kind": "action", "x": 80, "y": 176, "w": 114, "h": 32, "text": "提示参数越界/拦截"},
            {"id": "n4", "kind": "action", "x": 230, "y": 238, "w": 146, "h": 34, "text": "更新配置/字典并刷新\n全局参数运行时缓存"},
            {"id": "n5", "kind": "action", "x": 390, "y": 238, "w": 132, "h": 38, "text": "更新账号态(解封清零)\n强制写审计日志(失败回滚)"},
            {"id": "n6", "kind": "action", "x": 80, "y": 304, "w": 114, "h": 32, "text": "展示生效结果/审计列表"},
            {"id": "e", "kind": "end", "x": 80, "y": 358},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "d1"},
            {"src": "d1", "dst": "n3", "label": "非法", "src_side": "left", "dst_side": "right", "lx": 176, "ly": 169},
            {"src": "d1", "dst": "n4", "label": "通过", "src_side": "bottom", "dst_side": "top", "lx": 250, "ly": 206},
            {"src": "n4", "dst": "n5", "src_side": "right", "dst_side": "left"},
            {"src": "n5", "dst": "n6", "src_side": "bottom", "dst_side": "right", "points": [(390, 304)]},
            {"src": "n3", "dst": "e", "src_side": "left", "dst_side": "left", "points": [(19, 176), (19, 358)]},
            {"src": "n6", "dst": "e"},
        ],
    }

    # ==========================================================
    # UC-04 食材入库与消耗状态管理（全宽重点）
    # ==========================================================
    specs["act_uc04"] = {
        "width": 660,
        "nodes": [
            {"id": "s", "kind": "start", "x": 330, "y": 22},
            {"id": "d0", "kind": "decision", "x": 330, "y": 64},
            # 左支：手动入库
            {"id": "l1", "kind": "action", "x": 168, "y": 118, "w": 248, "h": 36, "text": "填写食材、数量、金额、购买日和分区\n按字典推算过期日，允许手选"},
            {"id": "l2", "kind": "action", "x": 168, "y": 178, "w": 248, "h": 36, "text": "按居家人数与历史耗速估算消耗天数\n超过剩余天数时提醒，改过期日后重算"},
            {"id": "l3", "kind": "action", "x": 168, "y": 242, "w": 248, "h": 36, "text": "确认后按剩余天数确定初始状态并入库\n金额为正时按购买日记食品账"},
            # 右支：消耗与过期丢弃
            {"id": "r1", "kind": "action", "x": 496, "y": 118, "w": 240, "h": 36, "text": "选在库食材点击“已用完/部分扣减”\n或“过期丢弃”/修改存放分区"},
            {"id": "r2", "kind": "action", "x": 496, "y": 178, "w": 240, "h": 36, "text": "校验扣减量 ≤ 当前余量\n按比例折算消耗/浪费份数与浪费金额"},
            {"id": "r3", "kind": "action", "x": 496, "y": 242, "w": 240, "h": 36, "text": "记录居家人数与耗时，更新余量\n余量归零才进入终态并停止提醒"},
            {"id": "e", "kind": "end", "x": 330, "y": 312},
        ],
        "edges": [
            {"src": "s", "dst": "d0"},
            {"src": "d0", "dst": "l1", "label": "手动入库", "src_side": "left", "dst_side": "top", "points": [(168, 64)], "lx": 245, "ly": 57},
            {"src": "d0", "dst": "r1", "label": "消耗/丢弃/编辑", "src_side": "right", "dst_side": "top", "points": [(496, 64)], "lx": 420, "ly": 57},
            {"src": "l1", "dst": "l2"},
            {"src": "l2", "dst": "l3"},
            {"src": "r1", "dst": "r2"},
            {"src": "r2", "dst": "r3"},
            {"src": "l3", "dst": "e", "src_side": "bottom", "dst_side": "left", "points": [(168, 312)]},
            {"src": "r3", "dst": "e", "src_side": "bottom", "dst_side": "right", "points": [(496, 312)]},
        ],
    }
    specs["swim_uc04"] = {
        "lanes": [
            ("普通注册用户", 14, 174),
            ("FoodDictItem &\nConsumptionLog", 174, 356),
            ("FoodItem\n(冰箱食材)", 356, 544),
            ("ExpenseRecord\n(消费账单)", 544, 714),
        ],
        "nodes": [
            {"id": "s", "kind": "start", "x": 94, "y": 68},
            {"id": "n1", "kind": "action", "x": 94, "y": 116, "w": 138, "h": 34, "text": "填食材、数量与购买日\n选分区，核对过期日"},
            {"id": "n2", "kind": "action", "x": 265, "y": 116, "w": 158, "h": 36, "text": "查分区保质期与人均耗速\n结合人数估算消耗天数"},
            {"id": "n3", "kind": "action", "x": 450, "y": 116, "w": 162, "h": 36, "text": "预计耗时超过剩余天数则提示\n确认后校验并入库"},
            {"id": "n4", "kind": "action", "x": 629, "y": 116, "w": 146, "h": 34, "text": "金额为正时按购买日\n记食品支出"},
            {"id": "n5", "kind": "action", "x": 94, "y": 196, "w": 138, "h": 36, "text": "查看入库结果\n用后核销或丢弃"},
            {"id": "n6", "kind": "action", "x": 450, "y": 196, "w": 162, "h": 36, "text": "校验余量并扣减/置终态\n(已消耗/已丢弃停止提醒)"},
            {"id": "n7", "kind": "action", "x": 265, "y": 268, "w": 158, "h": 36, "text": "按比例折算份数与浪费额\n结合居家人数更新耗速流水"},
            {"id": "e", "kind": "end", "x": 94, "y": 268},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "n3", "src_side": "right", "dst_side": "left"},
            {"src": "n3", "dst": "n4", "src_side": "right", "dst_side": "left"},
            {"src": "n4", "dst": "n5", "src_side": "bottom", "dst_side": "top", "points": [(629, 158), (94, 158)], "label": "入库成功返回", "lx": 360, "ly": 152},
            {"src": "n5", "dst": "n6", "src_side": "right", "dst_side": "left"},
            {"src": "n6", "dst": "n7", "src_side": "bottom", "dst_side": "right", "points": [(450, 268)]},
            {"src": "n7", "dst": "e", "src_side": "left", "dst_side": "right"},
        ],
    }

    # ==========================================================
    # UC-05 小票/账单智能识别与预录入管理（全宽重点）
    # ==========================================================
    specs["act_uc05"] = {
        "width": 680,
        "nodes": [
            {"id": "s", "kind": "start", "x": 340, "y": 22},
            {"id": "d1", "kind": "decision", "x": 340, "y": 64},
            {"id": "n1a", "kind": "action", "x": 166, "y": 118, "w": 250, "h": 36, "text": "扫码(EAN13)或同步无条码菜场支付/\n生鲜订单（Iteration 1 Mock）"},
            {"id": "n1b", "kind": "action", "x": 514, "y": 118, "w": 250, "h": 36, "text": "拍照上传纸质购物小票(≤5MB)\n调用多模态大模型提取明细（Iter 2）"},
            {"id": "n2", "kind": "action", "x": 340, "y": 182, "w": 388, "h": 38, "text": "过滤无效行，保存单据购买日，按字典分类并建议过期日\n有实付总额且偏差超过 5% 时提示核对全批总额"},
            {"id": "n3", "kind": "action", "x": 340, "y": 252, "w": 410, "h": 38, "text": "预录入按食材与日用品分区，逐项判断是否标黄\n未命中字典、食材缺分区或过期日、小票置信度低于 0.85 时标黄"},
            {"id": "n4", "kind": "action", "x": 340, "y": 318, "w": 380, "h": 38, "text": "按需补填全批购买日、核对总额、逐条复核标黄项\n可改分类、数量、金额和过期日，或删除误识别行"},
            {"id": "n5", "kind": "action", "x": 340, "y": 380, "w": 420, "h": 36, "text": "确认后在同一事务内分流，只有食材入库\n金额为正时，按购买日分别记食品账或日用账"},
            {"id": "e", "kind": "end", "x": 340, "y": 438},
        ],
        "edges": [
            {"src": "s", "dst": "d1"},
            {"src": "d1", "dst": "n1a", "label": "条码/账单同步", "src_side": "left", "dst_side": "top", "points": [(166, 64)], "lx": 244, "ly": 57},
            {"src": "d1", "dst": "n1b", "label": "小票拍照(Iter 2)", "src_side": "right", "dst_side": "top", "points": [(514, 64)], "lx": 432, "ly": 57},
            {"src": "n1a", "dst": "n2", "src_side": "bottom", "dst_side": "top", "d_off": -174},
            {"src": "n1b", "dst": "n2", "src_side": "bottom", "dst_side": "top", "d_off": 174},
            {"src": "n2", "dst": "n3"},
            {"src": "n3", "dst": "n4"},
            {"src": "n4", "dst": "n5"},
            {"src": "n5", "dst": "e"},
        ],
    }
    specs["swim_uc05"] = {
        "lanes": [
            ("普通注册用户", 14, 168),
            ("条码账单接口(Mock)\n/ LLMService(Iter 2)", 168, 360),
            ("PreEntryItem\n(预录入过滤)", 360, 548),
            ("FoodItem & ExpenseRecord", 548, 738),
        ],
        "nodes": [
            {"id": "s", "kind": "start", "x": 91, "y": 68},
            {"id": "n1", "kind": "action", "x": 91, "y": 116, "w": 134, "h": 36, "text": "发起账单同步/扫码\n或拍照上传购物小票"},
            {"id": "n2", "kind": "action", "x": 264, "y": 116, "w": 168, "h": 38, "text": "返回明细、购买日与总额\n超时降级为手动录入"},
            {"id": "n3", "kind": "action", "x": 454, "y": 116, "w": 164, "h": 40, "text": "过滤后按字典分类\n分别判断批次告警和条目标黄"},
            {"id": "n4", "kind": "action", "x": 91, "y": 200, "w": 134, "h": 40, "text": "补齐购买日，核对总额\n复核标黄项后确认"},
            {"id": "n5", "kind": "action", "x": 454, "y": 200, "w": 164, "h": 38, "text": "校验后按购买日分流\n两类写入同一事务"},
            {"id": "n6", "kind": "action", "x": 643, "y": 182, "w": 164, "h": 36, "text": "食材写入库存\n金额为正时记食品账"},
            {"id": "n7", "kind": "action", "x": 643, "y": 252, "w": 164, "h": 36, "text": "日用品不入库\n金额为正时记日用账"},
            {"id": "n8", "kind": "action", "x": 91, "y": 304, "w": 134, "h": 34, "text": "查看分类条数\n和实际账单编号"},
            {"id": "e", "kind": "end", "x": 91, "y": 356},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "n3", "src_side": "right", "dst_side": "left"},
            {"src": "n3", "dst": "n4", "src_side": "bottom", "dst_side": "top", "points": [(454, 160), (91, 160)], "label": "渲染预录入分区列表", "lx": 270, "ly": 154},
            {"src": "n4", "dst": "n5", "src_side": "right", "dst_side": "left"},
            {"src": "n5", "dst": "n6", "src_side": "right", "dst_side": "left", "s_off": -8, "points": [(548, 192), (548, 182)]},
            {"src": "n5", "dst": "n7", "src_side": "right", "dst_side": "left", "s_off": 8, "points": [(548, 208), (548, 252)]},
            {"src": "n6", "dst": "n8", "src_side": "bottom", "dst_side": "right", "points": [(643, 218), (558, 218), (558, 304)]},
            {"src": "n7", "dst": "n8", "src_side": "bottom", "dst_side": "right", "points": [(643, 304)]},
            {"src": "n8", "dst": "e"},
        ],
    }

    # ==========================================================
    # UC-06 临期动态状态迁移与消息提醒（全宽重点）
    # ==========================================================
    specs["act_uc06"] = {
        "width": 680,
        "nodes": [
            {"id": "s", "kind": "start", "x": 340, "y": 22},
            {"id": "job", "kind": "decision", "x": 340, "y": 63},
            {"id": "n1", "kind": "action", "x": 161, "y": 123, "w": 258, "h": 36, "text": "J1 读取三个分区的预警阈值\n仅处理未到终态的食材"},
            {"id": "n2", "kind": "action", "x": 161, "y": 194, "w": 258, "h": 38, "text": "计算 D = 过期日 − 当天日期\n按分区更新状态和超期天数"},
            {"id": "n3", "kind": "action", "x": 487, "y": 123, "w": 306, "h": 36, "text": "J2 查询已到提醒时间的用户（默认 09:00）\n按当天日期和分区阈值筛选红色项，按人和日期去重"},
            {"id": "d1", "kind": "decision", "x": 487, "y": 194},
            {"id": "n4a", "kind": "action", "x": 391, "y": 267, "w": 170, "h": 42, "text": "合并推送一条微信消息\n失败最多重试两次，仍失败转站内"},
            {"id": "n4b", "kind": "action", "x": 573, "y": 267, "w": 150, "h": 42, "text": "合并写入一条站内提醒\n首页显示红点横幅"},
            {"id": "n5", "kind": "action", "x": 481, "y": 340, "w": 310, "h": 36, "text": "用户查看提醒后核销或丢弃，余量归零后停止提醒\n黄色和灰色项仅在站内展示"},
            {"id": "e", "kind": "end", "x": 340, "y": 401},
        ],
        "edges": [
            {"src": "s", "dst": "job"},
            {"src": "job", "dst": "n1", "src_side": "left", "dst_side": "top", "points": [(161, 63)], "label": "每日 00:05 或重启补跑", "lx": 242, "ly": 56},
            {"src": "job", "dst": "n3", "src_side": "right", "dst_side": "top", "points": [(487, 63)], "label": "每分钟或重启补跑", "lx": 422, "ly": 56},
            {"src": "n1", "dst": "n2"},
            {"src": "n2", "dst": "e", "src_side": "bottom", "dst_side": "left", "points": [(161, 401)]},
            {"src": "n3", "dst": "d1"},
            {"src": "d1", "dst": "n4a", "label": "待提醒且有授权", "src_side": "left", "dst_side": "top", "points": [(391, 194)], "lx": 431, "ly": 184},
            {"src": "d1", "dst": "n4b", "label": "待提醒但无授权", "src_side": "bottom", "dst_side": "top", "points": [(487, 222), (573, 222)], "lx": 530, "ly": 214},
            {"src": "d1", "dst": "e", "label": "无红色项或当天已处理", "src_side": "right", "dst_side": "right", "points": [(665, 194), (665, 401)], "lx": 580, "ly": 184},
            {"src": "n4a", "dst": "n5", "src_side": "bottom", "dst_side": "top", "d_off": -90},
            {"src": "n4b", "dst": "n5", "src_side": "bottom", "dst_side": "top", "d_off": 92},
            {"src": "n5", "dst": "e", "src_side": "bottom", "dst_side": "top", "s_off": -141},
        ],
    }
    specs["swim_uc06"] = {
        "lanes": [
            ("定时任务", 14, 174),
            ("SystemConfig & FoodItem", 174, 376),
            ("微信订阅与站内通知", 376, 558),
            ("普通注册用户", 558, 738),
        ],
        "nodes": [
            {"id": "s", "kind": "start", "x": 94, "y": 69},
            {"id": "job", "kind": "decision", "x": 94, "y": 108},
            {"id": "n1", "kind": "action", "x": 275, "y": 108, "w": 174, "h": 36, "text": "读取三个分区的阈值\n筛选非终态食材"},
            {"id": "n2", "kind": "action", "x": 275, "y": 164, "w": 174, "h": 36, "text": "按剩余天数重算状态\n分区更新状态与超期天数"},
            {"id": "e1", "kind": "end", "x": 467, "y": 164},
            {"id": "n3", "kind": "action", "x": 94, "y": 225, "w": 138, "h": 36, "text": "查询已到提醒时间的用户"},
            {"id": "n4", "kind": "action", "x": 275, "y": 225, "w": 174, "h": 36, "text": "按当天日期与分区阈值\n筛选红色临期食材"},
            {"id": "n5", "kind": "action", "x": 467, "y": 225, "w": 156, "h": 38, "text": "有红色项才合并发微信\n无授权或失败则转站内"},
            {"id": "n6", "kind": "action", "x": 648, "y": 225, "w": 154, "h": 38, "text": "查收微信卡片或站内提醒"},
            {"id": "n7", "kind": "action", "x": 648, "y": 288, "w": 154, "h": 36, "text": "按实际用量核销或丢弃"},
            {"id": "n8", "kind": "action", "x": 275, "y": 288, "w": 174, "h": 36, "text": "更新余量\n归零后进入终态，停止提醒"},
            {"id": "e2", "kind": "end", "x": 94, "y": 288},
        ],
        "edges": [
            {"src": "s", "dst": "job"},
            {"src": "job", "dst": "n1", "label": "J1 每日 00:05", "lx": 147, "ly": 100},
            {"src": "n1", "dst": "n2"},
            {"src": "n2", "dst": "e1"},
            {"src": "job", "dst": "n3", "label": "J2 每分钟", "lx": 126, "ly": 167},
            {"src": "n3", "dst": "n4"},
            {"src": "n4", "dst": "n5"},
            {"src": "n5", "dst": "n6"},
            {"src": "n6", "dst": "n7"},
            {"src": "n7", "dst": "n8"},
            {"src": "n8", "dst": "e2"},
        ],
    }

    # ==========================================================
    # UC-07 按现有/临期食材匹配菜谱（并排）
    # ==========================================================
    specs["act_uc07"] = {
        "width": 380,
        "nodes": [
            {"id": "s", "kind": "start", "x": 190, "y": 22},
            {"id": "n1", "kind": "action", "x": 190, "y": 64, "w": 220, "h": 32, "text": "进入“今晚吃什么”加载在库食材"},
            {"id": "d1", "kind": "decision", "x": 190, "y": 112},
            {"id": "n2a", "kind": "action", "x": 92, "y": 168, "w": 144, "h": 34, "text": "提示冰箱暂无食材\n推荐热门家常菜谱"},
            {"id": "n2b", "kind": "action", "x": 276, "y": 168, "w": 168, "h": 36, "text": "剔除忌口/过敏原；按命中率\n与临期×1.5加权分降序排序"},
            {"id": "n3", "kind": "action", "x": 276, "y": 232, "w": 168, "h": 36, "text": "查看菜谱做法与缺料列表\n(全命中0时放宽缺1~2料)"},
            {"id": "n4", "kind": "action", "x": 276, "y": 294, "w": 168, "h": 34, "text": "可选：缺失辅料导采购清单\n或做完按菜谱扣减库存"},
            {"id": "e", "kind": "end", "x": 190, "y": 354},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "d1"},
            {"src": "d1", "dst": "n2a", "label": "库存空", "src_side": "left", "dst_side": "top", "points": [(92, 112)], "lx": 134, "ly": 105},
            {"src": "d1", "dst": "n2b", "label": "有食材", "src_side": "right", "dst_side": "top", "points": [(276, 112)], "lx": 236, "ly": 105},
            {"src": "n2b", "dst": "n3"},
            {"src": "n3", "dst": "n4"},
            {"src": "n2a", "dst": "e", "src_side": "bottom", "dst_side": "left", "points": [(92, 354)]},
            {"src": "n4", "dst": "e", "src_side": "bottom", "dst_side": "right", "points": [(276, 354)]},
        ],
    }
    specs["swim_uc07"] = {
        "lanes": [("普通注册用户", 14, 150), ("FoodItem &\nRegisteredUser", 150, 306), ("Recipe & ShoppingItem", 306, 462)],
        "nodes": [
            {"id": "s", "kind": "start", "x": 82, "y": 66},
            {"id": "n1", "kind": "action", "x": 82, "y": 114, "w": 118, "h": 34, "text": "打开配菜页(可选\n指定1~3样临期菜)"},
            {"id": "n2", "kind": "action", "x": 228, "y": 114, "w": 136, "h": 36, "text": "拉取有效在库食材\n与个人忌口/过敏原"},
            {"id": "n3", "kind": "action", "x": 384, "y": 114, "w": 136, "h": 38, "text": "过滤忌口并计算\n临期×1.5加权匹配分"},
            {"id": "n4", "kind": "action", "x": 82, "y": 196, "w": 118, "h": 36, "text": "浏览排序菜谱详情\n选择导缺料或扣库存"},
            {"id": "n5", "kind": "action", "x": 384, "y": 196, "w": 136, "h": 34, "text": "缺料一键写入\nShoppingItem 清单"},
            {"id": "n6", "kind": "action", "x": 228, "y": 274, "w": 136, "h": 34, "text": "按菜谱批量扣减\nFoodItem 余量并记流水"},
            {"id": "e", "kind": "end", "x": 82, "y": 274},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "n3", "src_side": "right", "dst_side": "left"},
            {"src": "n3", "dst": "n4", "src_side": "bottom", "dst_side": "top", "points": [(384, 158), (82, 158)], "label": "返回推荐菜谱", "lx": 230, "ly": 152},
            {"src": "n4", "dst": "n5", "src_side": "right", "dst_side": "left", "label": "导缺料", "lx": 230, "ly": 189},
            {"src": "n4", "dst": "n6", "src_side": "bottom", "dst_side": "top", "points": [(82, 238), (228, 238)], "label": "扣库存", "lx": 156, "ly": 232},
            {"src": "n5", "dst": "e", "src_side": "bottom", "dst_side": "bottom", "points": [(384, 326), (82, 326)]},
            {"src": "n6", "dst": "e", "src_side": "left", "dst_side": "right"},
        ],
    }

    # ==========================================================
    # UC-08 买前选菜规划与采购清单管理（全宽重点）
    # ==========================================================
    specs["act_uc08"] = {
        "width": 680,
        "nodes": [
            {"id": "s", "kind": "start", "x": 340, "y": 22},
            {"id": "d1", "kind": "decision", "x": 340, "y": 64},
            {"id": "n1a", "kind": "action", "x": 176, "y": 122, "w": 268, "h": 38, "text": "买前先选1~N道想做的菜(如蚂蚁上树)\n自动拆解主料与调料，按居家人数缩放份量"},
            {"id": "n1b", "kind": "action", "x": 512, "y": 122, "w": 240, "h": 38, "text": "从配菜页导入缺失辅料\n或在采购清单页手动添加条目"},
            {"id": "n2", "kind": "action", "x": 176, "y": 188, "w": 268, "h": 36, "text": "只买缺料时，依次抵扣同一份库存副本\n全量生成时保留全部用料"},
            {"id": "n3", "kind": "action", "x": 340, "y": 258, "w": 430, "h": 38, "text": "合并同种且单位可换算的待购项，记录各道菜的用量\n预计耗时超过参考保质期时提醒，按上月损耗给出减量建议"},
            {"id": "n4", "kind": "action", "x": 340, "y": 324, "w": 420, "h": 34, "text": "可采纳减量/顶部切换人数刷新；超市弱网离线缓存勾选“已买到”"},
            {"id": "n5", "kind": "action", "x": 340, "y": 384, "w": 390, "h": 38, "text": "同步勾选后将已购项转入预录入，补录金额并复核\n确认后清单回写保留项，已删项解除关联，可重新转入"},
            {"id": "e", "kind": "end", "x": 340, "y": 436},
        ],
        "edges": [
            {"src": "s", "dst": "d1"},
            {"src": "d1", "dst": "n1a", "label": "买前选菜拆解", "src_side": "left", "dst_side": "top", "points": [(176, 64)], "lx": 250, "ly": 57},
            {"src": "d1", "dst": "n1b", "label": "缺料导入/手填", "src_side": "right", "dst_side": "top", "points": [(512, 64)], "lx": 430, "ly": 57},
            {"src": "n1a", "dst": "n2"},
            {"src": "n2", "dst": "n3", "src_side": "bottom", "dst_side": "top", "d_off": -120, "points": [(176, 224), (220, 224)]},
            {"src": "n1b", "dst": "n3", "src_side": "bottom", "dst_side": "top", "d_off": 120, "points": [(512, 224), (460, 224)]},
            {"src": "n3", "dst": "n4"},
            {"src": "n4", "dst": "n5"},
            {"src": "n5", "dst": "e"},
        ],
    }
    specs["swim_uc08"] = {
        "lanes": [
            ("普通注册用户", 14, 166),
            ("Recipe\n(买前选菜)", 166, 344),
            ("ShoppingItem\n(含离线缓存)", 344, 540),
            ("库存、耗速与月报\n预录入（UC-05）", 540, 738),
        ],
        "nodes": [
            {"id": "s", "kind": "start", "x": 90, "y": 68},
            {"id": "n1", "kind": "action", "x": 90, "y": 116, "w": 132, "h": 36, "text": "买前选菜(如蚂蚁上树)\n确认扣减/全量模式"},
            {"id": "n2", "kind": "action", "x": 255, "y": 116, "w": 154, "h": 38, "text": "拆解全部主料与调料\n按当前居家人数缩放"},
            {"id": "n3", "kind": "action", "x": 639, "y": 116, "w": 172, "h": 38, "text": "读取可用库存副本\n查询历史人均耗速与减量建议"},
            {"id": "n4", "kind": "action", "x": 442, "y": 196, "w": 172, "h": 40, "text": "按需抵扣副本，合并待购项\n显示耗速预警与减量建议"},
            {"id": "n5", "kind": "action", "x": 90, "y": 238, "w": 132, "h": 40, "text": "查看提示(可切人数/采纳)\n超市离线勾选“已买到”"},
            {"id": "n6", "kind": "action", "x": 442, "y": 260, "w": 172, "h": 36, "text": "联网同步，转入已购项\n保持已购待入库状态"},
            {"id": "n7", "kind": "action", "x": 639, "y": 260, "w": 172, "h": 36, "text": "创建预录入批次\n返回批次编号"},
            {"id": "n8", "kind": "action", "x": 90, "y": 337, "w": 132, "h": 36, "text": "核对条目并补录金额\n确认预录入批次"},
            {"id": "n9", "kind": "action", "x": 639, "y": 337, "w": 172, "h": 36, "text": "确认后分流入库和记账\n通知采购清单"},
            {"id": "n10", "kind": "action", "x": 442, "y": 395, "w": 172, "h": 36, "text": "保留项标记已入库\n已删项解除批次关联"},
            {"id": "e", "kind": "end", "x": 90, "y": 395},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "n3", "src_side": "right", "dst_side": "left"},
            {"src": "n3", "dst": "n4", "src_side": "bottom", "dst_side": "right", "points": [(639, 196)]},
            {"src": "n4", "dst": "n5", "src_side": "left", "dst_side": "right", "points": [(250, 196), (250, 228)], "d_off": -10},
            {"src": "n5", "dst": "n6", "src_side": "right", "dst_side": "left", "s_off": 10, "points": [(277, 248), (277, 260)]},
            {"src": "n6", "dst": "n7", "src_side": "right", "dst_side": "left"},
            {"src": "n7", "dst": "n8", "src_side": "bottom", "dst_side": "top", "points": [(639, 299), (90, 299)]},
            {"src": "n8", "dst": "n9", "src_side": "right", "dst_side": "left"},
            {"src": "n9", "dst": "n10", "src_side": "bottom", "dst_side": "right", "points": [(639, 395)], "label": "X10", "lx": 584, "ly": 387},
            {"src": "n10", "dst": "e", "src_side": "left", "dst_side": "right"},
        ],
    }

    # ==========================================================
    # UC-09 AI 临期智能配菜与方案留存（并排，Iter 2）
    # ==========================================================
    specs["act_uc09"] = {
        "width": 392,
        "nodes": [
            {"id": "s", "kind": "start", "x": 196, "y": 22},
            {"id": "n1", "kind": "action", "x": 196, "y": 64, "w": 244, "h": 34, "text": "勾选待消耗临期食材与最大烹饪时长\n点击“AI 帮我配菜”(或进入历史方案)"},
            {"id": "d1", "kind": "decision", "x": 196, "y": 116},
            {"id": "n2a", "kind": "action", "x": 92, "y": 172, "w": 146, "h": 34, "text": "超当日限额(默认10次)\n引导查历史或本地匹配"},
            {"id": "n2b", "kind": "action", "x": 286, "y": 172, "w": 172, "h": 36, "text": "脱敏拼装临期/人数/忌口\n调用 LLMService 生成菜谱"},
            {"id": "d2", "kind": "decision", "x": 286, "y": 228},
            {"id": "n3a", "kind": "action", "x": 92, "y": 280, "w": 146, "h": 34, "text": "超时(>8s)/格式非法\n自动降级本地匹配(UC-07)"},
            {"id": "n3b", "kind": "action", "x": 286, "y": 286, "w": 176, "h": 38, "text": "渲染1~3道创意菜谱并自动\n持久化写入 AIRecipeRecord"},
            {"id": "n4", "kind": "action", "x": 286, "y": 352, "w": 176, "h": 34, "text": "支持回看/复用导缺料/\n扣减库存/提交好用反馈"},
            {"id": "e", "kind": "end", "x": 196, "y": 408},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "d1"},
            {"src": "d1", "dst": "n2a", "label": "超限", "src_side": "left", "dst_side": "top", "points": [(92, 116)], "lx": 134, "ly": 109},
            {"src": "d1", "dst": "n2b", "label": "额度内", "src_side": "right", "dst_side": "top", "points": [(286, 116)], "lx": 244, "ly": 109},
            {"src": "n2b", "dst": "d2"},
            {"src": "d2", "dst": "n3a", "label": "异常", "src_side": "left", "dst_side": "top", "points": [(92, 228)], "lx": 190, "ly": 221},
            {"src": "d2", "dst": "n3b", "label": "成功", "src_side": "bottom", "dst_side": "top", "lx": 304, "ly": 255},
            {"src": "n3b", "dst": "n4"},
            {"src": "n2a", "dst": "e", "src_side": "left", "dst_side": "left", "points": [(12, 172), (12, 408)]},
            {"src": "n3a", "dst": "e", "src_side": "bottom", "dst_side": "left", "points": [(92, 408)]},
            {"src": "n4", "dst": "e", "src_side": "bottom", "dst_side": "right", "points": [(286, 408)]},
        ],
    }
    specs["swim_uc09"] = {
        "lanes": [("普通注册用户", 14, 150), ("AIRecipeRecord &\nSystemConfig", 150, 316), ("LLMService (Iter 2)", 316, 466)],
        "nodes": [
            {"id": "s", "kind": "start", "x": 82, "y": 66},
            {"id": "n1", "kind": "action", "x": 82, "y": 116, "w": 118, "h": 36, "text": "选临期菜与时长\n发起 AI 智能配菜"},
            {"id": "n2", "kind": "action", "x": 233, "y": 116, "w": 144, "h": 36, "text": "校验当日调用上限\n脱敏组装人数/忌口上下文"},
            {"id": "n3", "kind": "action", "x": 391, "y": 116, "w": 130, "h": 38, "text": "推理生成1~3道菜谱\n(超时8s熔断降级)"},
            {"id": "n4", "kind": "action", "x": 233, "y": 196, "w": 144, "h": 40, "text": "校验结构合法性并自动\n持久化存 AIRecipeRecord"},
            {"id": "n5", "kind": "action", "x": 82, "y": 266, "w": 118, "h": 40, "text": "查看方案/随时回看\n提交好用/不合适反馈"},
            {"id": "n6", "kind": "action", "x": 233, "y": 334, "w": 144, "h": 36, "text": "持久化反馈标签或一键\n复用导入采购清单"},
            {"id": "e", "kind": "end", "x": 82, "y": 386},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "n3", "src_side": "right", "dst_side": "left"},
            {"src": "n3", "dst": "n4", "src_side": "bottom", "dst_side": "right", "points": [(391, 196)]},
            {"src": "n4", "dst": "n5", "src_side": "bottom", "dst_side": "right", "points": [(233, 266)]},
            {"src": "n5", "dst": "n6", "src_side": "bottom", "dst_side": "left", "points": [(82, 334)]},
            {"src": "n6", "dst": "e", "src_side": "bottom", "dst_side": "right", "points": [(233, 386)]},
        ],
    }

    # ==========================================================
    # UC-10 月度饮食消费与损耗报告（全宽重点）
    # ==========================================================
    specs["act_uc10"] = {
        "width": 680,
        "nodes": [
            {"id": "s", "kind": "start", "x": 340, "y": 22},
            {"id": "n1", "kind": "action", "x": 340, "y": 66, "w": 390, "h": 34, "text": "每月1日02:00自动归档上月月报，或用户打开查看本月实时快照"},
            {"id": "n2", "kind": "action", "x": 340, "y": 124, "w": 450, "h": 38, "text": "并行拉取：当月食品账 C_food、剔除冰箱的日用非食材账 C_nonfood\n与食材消耗/过期丢弃流水(折算份数及浪费金额 C_waste)"},
            {"id": "d1", "kind": "decision", "x": 340, "y": 182},
            {"id": "n3a", "kind": "action", "x": 146, "y": 238, "w": 210, "h": 34, "text": "所选月份无流转或消费记录\n跳过除法并提示去入库/同步账单"},
            {"id": "n3b", "kind": "action", "x": 456, "y": 238, "w": 332, "h": 40, "text": "计算总花销 C_total=C_food+C_nonfood、食品占比 P_food、\n金额浪费率 W_cost 及无量纲 U / L_k / R_timely / 得分 S"},
            {"id": "n4", "kind": "action", "x": 456, "y": 304, "w": 332, "h": 36, "text": "渲染消费结构饼图、品类损耗柱状图与 Top 3\n支持下钻查看食品与日用品非食材消费明细"},
            {"id": "d2", "kind": "decision", "x": 456, "y": 356},
            {"id": "n5", "kind": "action", "x": 248, "y": 406, "w": 336, "h": 34, "text": "写入【减量建议系数=0.8】同步至下月采购清单(UC-08)"},
            {"id": "e", "kind": "end", "x": 540, "y": 406},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2"},
            {"src": "n2", "dst": "d1"},
            {"src": "d1", "dst": "n3a", "label": "无记录", "src_side": "left", "dst_side": "top", "points": [(146, 182)], "lx": 236, "ly": 175},
            {"src": "d1", "dst": "n3b", "label": "有数据", "src_side": "right", "dst_side": "top", "points": [(456, 182)], "lx": 404, "ly": 175},
            {"src": "n3b", "dst": "n4"},
            {"src": "n4", "dst": "d2"},
            {"src": "d2", "dst": "n5", "label": "L_k>20% 或 W_cost,k>20%", "src_side": "left", "dst_side": "top", "points": [(248, 356)], "lx": 338, "ly": 349},
            {"src": "d2", "dst": "e", "label": "未超标", "src_side": "right", "dst_side": "top", "points": [(540, 356)], "lx": 506, "ly": 349},
            {"src": "n3a", "dst": "e", "src_side": "left", "dst_side": "bottom", "points": [(24, 238), (24, 444), (540, 444)]},
            {"src": "n5", "dst": "e", "src_side": "right", "dst_side": "left"},
        ],
    }
    specs["swim_uc10"] = {
        "lanes": [
            ("普通注册用户", 14, 166),
            ("ExpenseRecord &\nConsumptionLog", 166, 360),
            ("MonthlyReport\n(双口径核算)", 360, 558),
            ("ShoppingItem\n(减量反哺)", 558, 738),
        ],
        "nodes": [
            {"id": "s", "kind": "start", "x": 90, "y": 68},
            {"id": "n1", "kind": "action", "x": 90, "y": 116, "w": 132, "h": 36, "text": "打开月度消费损耗报\n选择归档月或实时月"},
            {"id": "n2", "kind": "action", "x": 263, "y": 116, "w": 168, "h": 38, "text": "按月聚合食品账/日用账\n与消耗/浪费份数金额流水"},
            {"id": "n3", "kind": "action", "x": 459, "y": 116, "w": 172, "h": 40, "text": "核算 C_total/P_food/W_cost\n及无量纲 U/L_k/R_timely/S"},
            {"id": "n4", "kind": "action", "x": 90, "y": 204, "w": 132, "h": 40, "text": "查看消费饼图/损耗柱图\n下钻明细并确认减量建议"},
            {"id": "n5", "kind": "action", "x": 459, "y": 204, "w": 172, "h": 38, "text": "筛出 L_k>20% 或金额浪费\n>20% 品类生成0.8减量系数"},
            {"id": "n6", "kind": "action", "x": 648, "y": 204, "w": 154, "h": 38, "text": "同步减量策略至采购清单\n下月采买自动弹减量提醒"},
            {"id": "e", "kind": "end", "x": 90, "y": 292},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "n3", "src_side": "right", "dst_side": "left"},
            {"src": "n3", "dst": "n4", "src_side": "bottom", "dst_side": "top", "points": [(459, 160), (90, 160)], "label": "返回图表与明细", "lx": 270, "ly": 154},
            {"src": "n4", "dst": "n5", "src_side": "right", "dst_side": "left", "label": "确认应用", "lx": 264, "ly": 197},
            {"src": "n5", "dst": "n6", "src_side": "right", "dst_side": "left"},
            {"src": "n6", "dst": "e", "src_side": "bottom", "dst_side": "right", "points": [(648, 292)]},
        ],
    }

    # ==========================================================
    # UC-11a 浏览公开菜谱与保鲜常识（并排）
    # ==========================================================
    specs["act_uc11a"] = {
        "width": 374,
        "nodes": [
            {"id": "s", "kind": "start", "x": 187, "y": 22},
            {"id": "n1", "kind": "action", "x": 187, "y": 64, "w": 226, "h": 32, "text": "进入“发现菜谱”广场搜索/按分类筛选"},
            {"id": "n2", "kind": "action", "x": 187, "y": 120, "w": 236, "h": 34, "text": "查看已发布菜谱做法步骤或\n切换查看食材冷藏/冷冻保鲜常识"},
            {"id": "d1", "kind": "decision", "x": 187, "y": 176},
            {"id": "n3a", "kind": "action", "x": 92, "y": 236, "w": 146, "h": 36, "text": "游客点击生成清单/收藏:\n权限拦截引导登录账号"},
            {"id": "n3b", "kind": "action", "x": 278, "y": 236, "w": 154, "h": 36, "text": "已登录用户点击选菜:\n拆解原料联动采购(UC-08)"},
            {"id": "e", "kind": "end", "x": 187, "y": 304},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2"},
            {"src": "n2", "dst": "d1"},
            {"src": "d1", "dst": "n3a", "label": "游客操作", "src_side": "left", "dst_side": "top", "points": [(92, 176)], "lx": 134, "ly": 169},
            {"src": "d1", "dst": "n3b", "label": "注册用户", "src_side": "right", "dst_side": "top", "points": [(278, 176)], "lx": 236, "ly": 169},
            {"src": "n3a", "dst": "e", "src_side": "bottom", "dst_side": "left", "points": [(92, 304)]},
            {"src": "n3b", "dst": "e", "src_side": "bottom", "dst_side": "right", "points": [(278, 304)]},
        ],
    }
    specs["swim_uc11a"] = {
        "lanes": [("游客 / 注册用户", 14, 150), ("Recipe & 权限拦截", 150, 308), ("ShoppingItem (UC-08)", 308, 456)],
        "nodes": [
            {"id": "s", "kind": "start", "x": 82, "y": 66},
            {"id": "n1", "kind": "action", "x": 82, "y": 114, "w": 118, "h": 34, "text": "搜索菜谱/看保鲜常识\n点击生成买菜清单"},
            {"id": "n2", "kind": "action", "x": 229, "y": 114, "w": 138, "h": 36, "text": "查询已发布公开菜谱\n(无结果推热门精选)"},
            {"id": "d1", "kind": "decision", "x": 229, "y": 176},
            {"id": "n3", "kind": "action", "x": 82, "y": 176, "w": 118, "h": 34, "text": "弹窗引导先登录\n普通注册账号"},
            {"id": "n4", "kind": "action", "x": 382, "y": 176, "w": 128, "h": 36, "text": "提取全部主料调料\n跳转采购规划流程"},
            {"id": "n5", "kind": "action", "x": 82, "y": 248, "w": 118, "h": 32, "text": "浏览详情或确认采购"},
            {"id": "e", "kind": "end", "x": 82, "y": 302},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "d1"},
            {"src": "d1", "dst": "n3", "label": "游客", "src_side": "left", "dst_side": "right", "lx": 176, "ly": 169},
            {"src": "d1", "dst": "n4", "label": "已登录", "src_side": "right", "dst_side": "left", "lx": 280, "ly": 169},
            {"src": "n4", "dst": "n5", "src_side": "bottom", "dst_side": "right", "points": [(382, 248)]},
            {"src": "n3", "dst": "e", "src_side": "left", "dst_side": "left", "points": [(19, 176), (19, 302)]},
            {"src": "n5", "dst": "e"},
        ],
    }

    # ==========================================================
    # UC-11b 收藏与发布菜谱帖（并排，Iter 2）
    # ==========================================================
    specs["act_uc11b"] = {
        "width": 386,
        "nodes": [
            {"id": "s", "kind": "start", "x": 193, "y": 22},
            {"id": "d1", "kind": "decision", "x": 193, "y": 64},
            {"id": "n1a", "kind": "action", "x": 82, "y": 122, "w": 134, "h": 36, "text": "点击收藏/取消收藏\n更新个人菜谱收藏夹"},
            {"id": "n1b", "kind": "action", "x": 284, "y": 122, "w": 176, "h": 38, "text": "填写标题(2~30字)、原料步骤\n上传成品图(≤3张,单张≤5MB)"},
            {"id": "d2", "kind": "decision", "x": 284, "y": 182},
            {"id": "n2a", "kind": "action", "x": 110, "y": 240, "w": 152, "h": 34, "text": "字段为空或图片超限\n保留草稿拦截并提示"},
            {"id": "n2b", "kind": "action", "x": 292, "y": 240, "w": 158, "h": 36, "text": "保存置【待审核】状态\n进入内容管理员审核队列"},
            {"id": "n3", "kind": "action", "x": 200, "y": 308, "w": 270, "h": 34, "text": "扩展：被驳回可改后重提；发现违规可提交举报工单"},
            {"id": "e", "kind": "end", "x": 200, "y": 364},
        ],
        "edges": [
            {"src": "s", "dst": "d1"},
            {"src": "d1", "dst": "n1a", "label": "收藏", "src_side": "left", "dst_side": "top", "points": [(82, 64)], "lx": 134, "ly": 57},
            {"src": "d1", "dst": "n1b", "label": "发布原创", "src_side": "right", "dst_side": "top", "points": [(284, 64)], "lx": 242, "ly": 57},
            {"src": "n1b", "dst": "d2"},
            {"src": "d2", "dst": "n2a", "label": "非法", "src_side": "left", "dst_side": "top", "points": [(110, 182)], "lx": 196, "ly": 175},
            {"src": "d2", "dst": "n2b", "label": "合规", "src_side": "bottom", "dst_side": "top", "lx": 304, "ly": 209},
            {"src": "n1a", "dst": "n3", "src_side": "left", "dst_side": "left", "points": [(12, 122), (12, 308)]},
            {"src": "n2a", "dst": "n3", "src_side": "bottom", "dst_side": "top", "d_off": -90},
            {"src": "n2b", "dst": "n3", "src_side": "bottom", "dst_side": "top", "d_off": 92},
            {"src": "n3", "dst": "e"},
        ],
    }
    specs["swim_uc11b"] = {
        "lanes": [("普通注册用户", 14, 150), ("Recipe (原创/收藏)", 150, 310), ("ReportTicket (举报)", 310, 462)],
        "nodes": [
            {"id": "s", "kind": "start", "x": 82, "y": 66},
            {"id": "n1", "kind": "action", "x": 82, "y": 116, "w": 118, "h": 36, "text": "收藏、提交原创菜谱\n或对违规帖点击举报"},
            {"id": "n2", "kind": "action", "x": 230, "y": 116, "w": 138, "h": 38, "text": "校验标题/步骤与图片\n(≤3张,5MB)防超限"},
            {"id": "n3", "kind": "action", "x": 230, "y": 192, "w": 138, "h": 38, "text": "写收藏表或置 Recipe\n为【待审核】进队列"},
            {"id": "n4", "kind": "action", "x": 386, "y": 192, "w": 130, "h": 38, "text": "创建社区举报工单\n推送至管理员队列"},
            {"id": "n5", "kind": "action", "x": 82, "y": 270, "w": 118, "h": 36, "text": "接收提交成功回执\n(驳回可修改重提)"},
            {"id": "e", "kind": "end", "x": 82, "y": 328},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "n3"},
            {"src": "n1", "dst": "n4", "src_side": "bottom", "dst_side": "top", "points": [(82, 160), (386, 160)], "label": "违规举报", "lx": 334, "ly": 154},
            {"src": "n3", "dst": "n5", "src_side": "bottom", "dst_side": "right", "points": [(230, 270)]},
            {"src": "n4", "dst": "n5", "src_side": "bottom", "dst_side": "right", "points": [(386, 270)]},
            {"src": "n5", "dst": "e"},
        ],
    }

    # ==========================================================
    # UC-12 菜谱内容审核与举报处理（并排，Iter 1/2）
    # ==========================================================
    specs["act_uc12"] = {
        "width": 388,
        "nodes": [
            {"id": "s", "kind": "start", "x": 194, "y": 22},
            {"id": "n1", "kind": "action", "x": 194, "y": 66, "w": 258, "h": 36, "text": "进入审核台打开待上架官方菜谱(Iter 1)\n或用户待审核投稿/举报工单(Iter 2)"},
            {"id": "n2", "kind": "action", "x": 194, "y": 124, "w": 244, "h": 32, "text": "检查并发冲突(防止其他管理员重复处理)"},
            {"id": "d1", "kind": "decision", "x": 194, "y": 176},
            {"id": "n3a", "kind": "action", "x": 96, "y": 236, "w": 152, "h": 36, "text": "审核通过置【已发布】\n(可设首页精选/驳回不实举报)"},
            {"id": "n3b", "kind": "action", "x": 292, "y": 236, "w": 156, "h": 36, "text": "填≥5字处理原因(空则拦)\n置【已驳回】或【已下架】"},
            {"id": "n4", "kind": "action", "x": 194, "y": 304, "w": 244, "h": 32, "text": "向原发帖用户发送审核/处理结果站内通知"},
            {"id": "e", "kind": "end", "x": 194, "y": 358},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2"},
            {"src": "n2", "dst": "d1"},
            {"src": "d1", "dst": "n3a", "label": "内容合规", "src_side": "left", "dst_side": "top", "points": [(96, 176)], "lx": 140, "ly": 169},
            {"src": "d1", "dst": "n3b", "label": "违规/虚假", "src_side": "right", "dst_side": "top", "points": [(292, 176)], "lx": 248, "ly": 169},
            {"src": "n3a", "dst": "n4", "src_side": "bottom", "dst_side": "top", "d_off": -60, "points": [(96, 272), (134, 272)]},
            {"src": "n3b", "dst": "n4", "src_side": "bottom", "dst_side": "top", "d_off": 60, "points": [(292, 272), (254, 272)]},
            {"src": "n4", "dst": "e"},
        ],
    }
    specs["swim_uc12"] = {
        "lanes": [("ContentAdmin\n(内容管理员)", 14, 148), ("Recipe & ReportTicket", 148, 314), ("站内通知服务", 314, 462)],
        "nodes": [
            {"id": "s", "kind": "start", "x": 81, "y": 66},
            {"id": "n1", "kind": "action", "x": 81, "y": 116, "w": 116, "h": 36, "text": "查阅官方/投稿菜谱\n或举报工单详情"},
            {"id": "n2", "kind": "action", "x": 231, "y": 116, "w": 144, "h": 36, "text": "乐观锁校验工单未并发\n处理；驳回校验≥5字原因"},
            {"id": "d1", "kind": "decision", "x": 231, "y": 176},
            {"id": "n3", "kind": "action", "x": 81, "y": 176, "w": 116, "h": 34, "text": "提示原因不足或\n工单已被处理"},
            {"id": "n4", "kind": "action", "x": 231, "y": 238, "w": 144, "h": 36, "text": "更新菜谱态(已发布/\n已驳回/已下架)及精选"},
            {"id": "n5", "kind": "action", "x": 388, "y": 238, "w": 128, "h": 36, "text": "向原发帖用户推送\n审核结果与原因通知"},
            {"id": "n6", "kind": "action", "x": 81, "y": 302, "w": 116, "h": 32, "text": "刷新审核/工单列表"},
            {"id": "e", "kind": "end", "x": 81, "y": 354},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "n2", "src_side": "right", "dst_side": "left"},
            {"src": "n2", "dst": "d1"},
            {"src": "d1", "dst": "n3", "label": "拦截", "src_side": "left", "dst_side": "right", "lx": 176, "ly": 169},
            {"src": "d1", "dst": "n4", "label": "合法", "src_side": "bottom", "dst_side": "top", "lx": 250, "ly": 206},
            {"src": "n4", "dst": "n5", "src_side": "right", "dst_side": "left"},
            {"src": "n5", "dst": "n6", "src_side": "bottom", "dst_side": "right", "points": [(388, 302)]},
            {"src": "n3", "dst": "e", "src_side": "left", "dst_side": "left", "points": [(19, 176), (19, 354)]},
            {"src": "n6", "dst": "e"},
        ],
    }

    return specs


def main():
    specs = build_specs()
    rendered = []
    for name, sp in specs.items():
        svg, w, h = render_activity_or_swimlane(sp)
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
    print(f"Successfully rendered {len(rendered)} activity & swimlane PNGs.")


if __name__ == "__main__":
    main()
