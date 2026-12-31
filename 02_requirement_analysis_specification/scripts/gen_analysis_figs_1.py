# -*- coding: utf-8 -*-
"""
阶段 1A：生成 鲜厨管家需求分析规约 的：
- 系统总体流程活动图 (act_overall.png)
- 5 张核心生命周期状态图 (state_fooditem, state_preentry, state_user, state_shopping, state_recipe)
（标准 UML 2.5 分析类图已独立由 gen_uml_classes.py 维护）
"""
import sys
from pathlib import Path
from playwright.sync_api import sync_playwright

sys.path.insert(0, str(Path(__file__).parent))
from uml_engines import (
    render_activity_or_swimlane,
    render_state_diagram,
)

BASE_DIR = Path(__file__).resolve().parent.parent
FIG_DIR = BASE_DIR / "figures"
SVG_DIR = BASE_DIR / "svg"
TMP_DIR = BASE_DIR / ".cache_html"
for _d in (FIG_DIR, SVG_DIR, TMP_DIR):
    _d.mkdir(parents=True, exist_ok=True)


def get_overall_activity():
    return {
        "width": 540,
        "nodes": [
            {"id": "s", "kind": "start", "x": 270, "y": 22},
            {"id": "n1", "kind": "action", "x": 270, "y": 68, "w": 230, "h": 32, "text": "登录小程序并维护当前居家人数"},
            {"id": "d1", "kind": "decision", "x": 270, "y": 118},
            {"id": "n2a", "kind": "action", "x": 128, "y": 170, "w": 196, "h": 36, "text": "买前选菜拆解主料调料\n生成采购清单（含耗速预警）"},
            {"id": "n2b", "kind": "action", "x": 412, "y": 170, "w": 206, "h": 36, "text": "手动/扫码入库、同步支付/\n生鲜账单或拍照小票(Iter 2)"},
            {"id": "n3", "kind": "action", "x": 270, "y": 236, "w": 286, "h": 36, "text": "经预录入列表分流或手录：食材入冰箱记食品账\n餐巾纸等非食材剔除冰箱仅记日用账"},
            {"id": "n4", "kind": "action", "x": 270, "y": 298, "w": 286, "h": 32, "text": "每日定时扫描冷藏/冷冻/常温区迁移临期状态位"},
            {"id": "n5", "kind": "action", "x": 270, "y": 356, "w": 286, "h": 32, "text": "临期优先匹配菜谱 / AI配菜留存并扣减库存"},
            {"id": "n6", "kind": "action", "x": 270, "y": 414, "w": 286, "h": 36, "text": "按月生成饮食消费与损耗报告\n超标品类反哺下月采购减量建议"},
            {"id": "e", "kind": "end", "x": 270, "y": 468},
        ],
        "edges": [
            {"src": "s", "dst": "n1"},
            {"src": "n1", "dst": "d1"},
            {"src": "d1", "dst": "n2a", "label": "买前规划", "src_side": "left", "dst_side": "top", "points": [(128, 118)], "lx": 192, "ly": 112},
            {"src": "d1", "dst": "n2b", "label": "买后入库", "src_side": "right", "dst_side": "top", "points": [(412, 118)], "lx": 348, "ly": 112},
            {"src": "n2a", "dst": "n3", "label": "采购完成", "src_side": "bottom", "dst_side": "top", "d_off": -68, "points": [(128, 206), (202, 206)], "lx": 158, "ly": 199},
            {"src": "n2b", "dst": "n3", "src_side": "bottom", "dst_side": "top", "d_off": 68, "points": [(412, 206), (338, 206)]},
            {"src": "n3", "dst": "n4"},
            {"src": "n4", "dst": "n5"},
            {"src": "n5", "dst": "n6"},
            {"src": "n6", "dst": "e"},
        ],
    }


def get_state_diagrams():
    return {
        "state_fooditem": {
            "title": "FoodItem（冰箱食材）生命周期　D = 过期日 − 当天日期，图示为默认阈值，常温同冷藏",
            "width": 780,
            "height": 328,
            "states": [
                {"id": "st", "kind": "start", "x": 75, "y": 74},
                {"id": "check", "kind": "choice", "x": 390, "y": 74, "w": 26, "h": 20},
                {"id": "s1", "kind": "state", "x": 112, "y": 157, "w": 152, "h": 60, "name": "正常使用", "sub": "绿色 · D > T_near\n冷藏 > 3 天，冷冻 > 7 天", "fill": "#f0fdf4"},
                {"id": "s2", "kind": "state", "x": 298, "y": 157, "w": 152, "h": 60, "name": "接近临期", "sub": "黄色 · T_urgent < D ≤ T_near\n冷藏 2～3 天，冷冻 4～7 天", "fill": "#fefce8"},
                {"id": "s3", "kind": "state", "x": 482, "y": 157, "w": 152, "h": 60, "name": "临期", "sub": "红色 · 0 ≤ D ≤ T_urgent\n冷藏 0～1 天，冷冻 0～3 天", "fill": "#fef2f2"},
                {"id": "s4", "kind": "state", "x": 668, "y": 157, "w": 152, "h": 60, "name": "超期 N 天", "sub": "灰色 · D < 0\n按日期差重算 N = −D", "fill": "#f1f5f9"},
                {"id": "empty", "kind": "choice", "x": 390, "y": 229, "w": 26, "h": 20},
                {"id": "s5", "kind": "state", "x": 221, "y": 282, "w": 146, "h": 46, "name": "已消耗（终态）", "sub": "记录消耗，停止提醒"},
                {"id": "s6", "kind": "state", "x": 559, "y": 282, "w": 146, "h": 46, "name": "已丢弃（终态）", "sub": "折算浪费金额，停止提醒"},
                {"id": "en", "kind": "end", "x": 390, "y": 282},
            ],
            "transitions": [
                {"src": "st", "dst": "check", "s_side": "right", "d_side": "left", "label": "入库时按 D 判定初始状态", "l_pos": (214, 66)},
                {"src": "check", "dst": "s1", "s_side": "bottom", "d_side": "top", "pts": [(390, 94), (112, 94)], "label": "[D > T_near]", "l_pos": (76, 111)},
                {"src": "check", "dst": "s2", "s_side": "bottom", "d_side": "top", "pts": [(390, 106), (298, 106)], "label": "[T_urgent < D ≤ T_near]", "l_pos": (232, 117)},
                {"src": "check", "dst": "s3", "s_side": "bottom", "d_side": "top", "pts": [(390, 106), (482, 106)], "label": "[0 ≤ D ≤ T_urgent]", "l_pos": (540, 117)},
                {"src": "check", "dst": "s4", "s_side": "bottom", "d_side": "top", "pts": [(390, 94), (668, 94)], "label": "[D < 0]", "l_pos": (696, 111)},
                {"src": "s4", "dst": "check", "s_side": "right", "d_side": "right", "pts": [(756, 157), (756, 74)], "label": "任一在库状态，按日或在分区、过期日变更时重算", "l_pos": (582, 66)},
                {"src": "s1", "dst": "empty", "s_side": "bottom", "d_side": "left", "pts": [(112, 229)], "label": "余量归零", "l_pos": (204, 219)},
                {"src": "s2", "dst": "empty", "s_side": "bottom", "d_side": "left", "pts": [(298, 229)]},
                {"src": "s3", "dst": "empty", "s_side": "bottom", "d_side": "right", "pts": [(482, 229)]},
                {"src": "s4", "dst": "empty", "s_side": "bottom", "d_side": "right", "pts": [(668, 229)], "label": "余量归零", "l_pos": (576, 219)},
                {"src": "empty", "dst": "s5", "s_side": "bottom", "d_side": "top", "pts": [(390, 249), (221, 249)], "label": "[最后一次为消耗]", "l_pos": (305, 244)},
                {"src": "empty", "dst": "s6", "s_side": "bottom", "d_side": "top", "pts": [(390, 249), (559, 249)], "label": "[最后一次为丢弃]", "l_pos": (476, 244)},
                {"src": "s5", "dst": "en", "s_side": "right", "d_side": "left"},
                {"src": "s6", "dst": "en", "s_side": "left", "d_side": "right"},
            ],
        },
        "state_preentry": {
            "title": "PreEntryItem（预录入条目）状态图　总额偏差超过 5% 只要求核对批次总额",
            "width": 760,
            "height": 265,
            "states": [
                {"id": "st", "kind": "start", "x": 36, "y": 130},
                {"id": "s1", "kind": "state", "x": 135, "y": 130, "w": 116, "h": 54, "name": "过滤与分类", "sub": "建批时处理，不落库"},
                {"id": "s2", "kind": "state", "x": 325, "y": 194, "w": 146, "h": 54, "name": "待人工复核（标黄）", "sub": "逐条核对信息", "fill": "#fefce8"},
                {"id": "s3", "kind": "state", "x": 325, "y": 76, "w": 146, "h": 50, "name": "待用户确认", "sub": "核对购买日与批次总额"},
                {"id": "s4", "kind": "state", "x": 586, "y": 71, "w": 166, "h": 48, "name": "食材已入库", "sub": "金额为正时记食品账", "fill": "#f0fdf4"},
                {"id": "s5", "kind": "state", "x": 586, "y": 140, "w": 166, "h": 48, "name": "日用品已确认", "sub": "金额为正时记日用账", "fill": "#eff6ff"},
                {"id": "s6", "kind": "state", "x": 586, "y": 209, "w": 166, "h": 42, "name": "已删除", "fill": "#f1f5f9"},
                {"id": "en", "kind": "end", "x": 718, "y": 140},
            ],
            "transitions": [
                {"src": "st", "dst": "s1", "s_side": "right", "d_side": "left"},
                {"src": "s1", "dst": "s2", "s_side": "bottom", "d_side": "left", "pts": [(135, 194)], "label": "[未命中字典、食材缺分区或过期日\n或小票置信度 < 0.85]", "l_pos": (157, 211)},
                {"src": "s1", "dst": "s3", "s_side": "top", "d_side": "left", "pts": [(135, 76)], "label": "[无需单项复核]", "l_pos": (194, 68)},
                {"src": "s2", "dst": "s3", "s_side": "top", "d_side": "bottom", "label": "核对无误", "l_pos": (356, 137)},
                {"src": "s3", "dst": "s4", "s_side": "right", "d_side": "left", "s_off": -5, "label": "确认食材", "l_pos": (451, 63)},
                {"src": "s3", "dst": "s5", "s_side": "right", "d_side": "left", "s_off": 7, "pts": [(451, 83), (451, 140)], "label": "确认日用", "l_pos": (477, 132)},
                {"src": "s3", "dst": "s6", "s_side": "right", "d_side": "left", "s_off": 17, "d_off": -9, "pts": [(416, 93), (416, 200)], "label": "删除", "l_pos": (457, 192)},
                {"src": "s2", "dst": "s6", "s_side": "bottom", "d_side": "bottom", "pts": [(325, 240), (586, 240)], "label": "删除待复核项", "l_pos": (457, 232)},
                {"src": "s4", "dst": "en", "s_side": "right", "d_side": "top", "pts": [(718, 71)]},
                {"src": "s5", "dst": "en", "s_side": "right", "d_side": "left"},
                {"src": "s6", "dst": "en", "s_side": "right", "d_side": "bottom", "pts": [(718, 209)]},
            ],
        },
        "state_user": {
            "title": "User（用户账号）安全认证与参数化风控状态图",
            "width": 720,
            "height": 230,
            "states": [
                {"id": "st", "kind": "start", "x": 38, "y": 105},
                {"id": "s1", "kind": "state", "x": 145, "y": 105, "w": 105, "h": 48, "name": "未注册", "sub": "游客浏览状态"},
                {"id": "s2", "kind": "state", "x": 335, "y": 105, "w": 125, "h": 54, "name": "正常", "sub": "failedCount < K_max", "fill": "#f0fdf4"},
                {"id": "s3", "kind": "state", "x": 575, "y": 64, "w": 152, "h": 54, "name": "临时锁定", "sub": "持续 T_lock 分钟(可配)", "fill": "#fefce8"},
                {"id": "s4", "kind": "state", "x": 575, "y": 168, "w": 152, "h": 50, "name": "管理员封禁", "sub": "拒绝登录 · 写审计日志", "fill": "#fef2f2"},
            ],
            "transitions": [
                {"src": "st", "dst": "s1", "s_side": "right", "d_side": "left"},
                {"src": "s1", "dst": "s2", "s_side": "right", "d_side": "left", "label": "注册/微信建号", "l_pos": (235, 94)},
                {"src": "s2", "dst": "s3", "s_side": "top", "d_side": "left", "d_off": -8, "pts": [(335, 56)], "label": "密码错达 K_max 次", "l_pos": (418, 48)},
                {"src": "s3", "dst": "s2", "s_side": "left", "d_side": "right", "s_off": 14, "d_off": -12, "pts": [(448, 78), (448, 93)], "label": "锁定满 T_lock 到期", "l_pos": (452, 114)},
                {"src": "s2", "dst": "s4", "s_side": "bottom", "d_side": "left", "s_off": -10, "d_off": 10, "pts": [(325, 178)], "label": "系统管理员封禁", "l_pos": (420, 192)},
                {"src": "s4", "dst": "s2", "s_side": "left", "d_side": "bottom", "s_off": -10, "d_off": 25, "pts": [(360, 158)], "label": "解封并清零计数", "l_pos": (438, 150)},
            ],
        },
        "state_shopping": {
            "title": "ShoppingItem（采购清单项）全周期状态图",
            "width": 760,
            "height": 220,
            "states": [
                {"id": "st", "kind": "start", "x": 34, "y": 102},
                {"id": "s1", "kind": "state", "x": 166, "y": 102, "w": 140, "h": 52, "name": "待采购", "sub": "选菜拆解或手动添加", "fill": "#fefce8"},
                {"id": "s2", "kind": "state", "x": 382, "y": 102, "w": 176, "h": 52, "name": "已购待入库", "sub": "SHOP-06 仅建批，状态不变", "fill": "#eff6ff"},
                {"id": "s3", "kind": "state", "x": 625, "y": 76, "w": 118, "h": 44, "name": "已转入冰箱", "fill": "#f0fdf4"},
                {"id": "s4", "kind": "state", "x": 625, "y": 171, "w": 118, "h": 42, "name": "已移除", "fill": "#f1f5f9"},
                {"id": "en", "kind": "end", "x": 720, "y": 122},
            ],
            "transitions": [
                {"src": "st", "dst": "s1", "s_side": "right", "d_side": "left", "label": "加清单", "l_pos": (70, 94)},
                {"src": "s1", "dst": "s2", "s_side": "right", "d_side": "left", "s_off": -10, "d_off": -10, "label": "勾选已购", "l_pos": (265, 85)},
                {"src": "s2", "dst": "s1", "s_side": "left", "d_side": "right", "s_off": 10, "d_off": 10, "label": "取消勾选", "l_pos": (265, 126)},
                {"src": "s2", "dst": "s2", "s_side": "top", "d_side": "top", "s_off": -64, "d_off": 64, "pts": [(318, 55), (446, 55)], "label": "批次中已删项解除关联，可再次转入", "l_pos": (382, 47)},
                {"src": "s1", "dst": "s4", "s_side": "bottom", "d_side": "left", "pts": [(166, 182)], "d_off": 11, "label": "从清单移除", "l_pos": (286, 174)},
                {"src": "s2", "dst": "s4", "s_side": "bottom", "d_side": "left", "pts": [(382, 160)], "d_off": -11, "label": "从清单移除", "l_pos": (467, 152)},
                {"src": "s2", "dst": "s3", "s_side": "right", "d_side": "left", "pts": [(484, 102), (484, 76)], "label": "PRE-04 确认\nX10 回写保留项", "l_pos": (520, 55)},
                {"src": "s3", "dst": "en", "s_side": "right", "d_side": "top", "pts": [(720, 76)]},
                {"src": "s4", "dst": "en", "s_side": "right", "d_side": "bottom", "pts": [(720, 171)]},
            ],
        },
        "state_recipe": {
            "title": "Recipe（社区公开菜谱）发布与审核状态图（含 Iteration 2 举报下架）",
            "width": 740,
            "height": 250,
            "states": [
                {"id": "st", "kind": "start", "x": 36, "y": 115},
                {"id": "s1", "kind": "state", "x": 135, "y": 115, "w": 104, "h": 48, "name": "编辑草稿", "sub": "填写步骤/配图"},
                {"id": "s2", "kind": "state", "x": 310, "y": 115, "w": 118, "h": 50, "name": "待审核", "sub": "进入管理员队列", "fill": "#fefce8"},
                {"id": "s3", "kind": "state", "x": 510, "y": 68, "w": 138, "h": 52, "name": "已发布", "sub": "全员可见/可设精选", "fill": "#f0fdf4"},
                {"id": "s4", "kind": "state", "x": 510, "y": 194, "w": 138, "h": 50, "name": "已驳回", "sub": "附原因通知作者", "fill": "#fef2f2"},
                {"id": "s5", "kind": "state", "x": 672, "y": 122, "w": 96, "h": 48, "name": "已下架", "sub": "举报核实", "fill": "#f1f5f9"},
            ],
            "transitions": [
                {"src": "st", "dst": "s1", "s_side": "right", "d_side": "left"},
                {"src": "s1", "dst": "s2", "s_side": "right", "d_side": "left", "label": "提交审核", "l_pos": (218, 105)},
                {"src": "s2", "dst": "s3", "s_side": "top", "d_side": "left", "pts": [(310, 68)], "label": "审核通过", "l_pos": (378, 60)},
                {"src": "s2", "dst": "s4", "s_side": "bottom", "d_side": "left", "pts": [(310, 194)], "label": "审核驳回", "l_pos": (378, 206)},
                {"src": "s4", "dst": "s2", "s_side": "top", "d_side": "bottom", "s_off": -35, "d_off": 24, "pts": [(475, 158), (334, 158)], "label": "修改重提", "l_pos": (408, 152)},
                {"src": "s3", "dst": "s5", "s_side": "right", "d_side": "top", "pts": [(672, 68)], "label": "Iter 2 举报下架", "l_pos": (636, 58)},
            ],
        },
    }


def main():
    items = []
    svg, w, h = render_activity_or_swimlane(get_overall_activity())
    items.append(("act_overall", svg, w, h))

    for name, sspec in get_state_diagrams().items():
        svg, w, h = render_state_diagram(sspec)
        items.append((name, svg, w, h))

    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page(device_scale_factor=2.4)
        for name, svg_text, w, h in items:
            (SVG_DIR / f"{name}.svg").write_text('<?xml version="1.0" encoding="UTF-8"?>\n' + svg_text, encoding="utf-8")
            hf = TMP_DIR / f"{name}.html"
            hf.write_text(f'<!DOCTYPE html><html><body style="margin:0;padding:0;background:#fff;">{svg_text}</body></html>', encoding="utf-8")
            page.set_viewport_size({"width": int(w), "height": int(h)})
            page.goto(hf.as_uri(), wait_until="networkidle")
            page.screenshot(path=str(FIG_DIR / f"{name}.png"), full_page=True)
            print(f"Rendered {name}.png ({w}x{h})")
        browser.close()


if __name__ == "__main__":
    main()
