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
            "title": "FoodItem（冰箱食材）生命周期动态状态图 — 覆盖冷藏 / 冷冻 / 常温全分区",
            "width": 780,
            "height": 340,
            "states": [
                {"id": "st", "kind": "start", "x": 38, "y": 110},
                {"id": "s1", "kind": "state", "x": 145, "y": 110, "w": 116, "h": 62, "name": "正常使用", "sub": "绿色 · D > T_near\n冷藏>3天 / 冷冻>7天", "fill": "#f0fdf4"},
                {"id": "s2", "kind": "state", "x": 325, "y": 110, "w": 122, "h": 62, "name": "接近临期", "sub": "黄色 · 首页置顶\n冷藏1~3天/冷冻3~7天", "fill": "#fefce8"},
                {"id": "s3", "kind": "state", "x": 510, "y": 110, "w": 122, "h": 62, "name": "临期", "sub": "红色 · 每日微信提醒\n冷藏0~1天/冷冻0~3天", "fill": "#fef2f2"},
                {"id": "s4", "kind": "state", "x": 692, "y": 110, "w": 122, "h": 62, "name": "超期 N 天", "sub": "灰色 · 待清理分组\nD < 0 · 每日 N+1", "fill": "#f1f5f9"},
                {"id": "s5", "kind": "state", "x": 255, "y": 270, "w": 146, "h": 50, "name": "已消耗（终态）", "sub": "停止提醒 · 写入消耗流水"},
                {"id": "s6", "kind": "state", "x": 545, "y": 270, "w": 156, "h": 50, "name": "已丢弃（终态）", "sub": "停止提醒 · 折算浪费金额"},
                {"id": "en", "kind": "end", "x": 720, "y": 270},
            ],
            "transitions": [
                {"src": "st", "dst": "s1", "s_side": "right", "d_side": "left", "label": "入库", "l_pos": (66, 97)},
                {"src": "s1", "dst": "s2", "s_side": "right", "d_side": "left", "label": "定时扫描\n[D≤T_near]", "l_pos": (233, 83)},
                {"src": "s2", "dst": "s3", "s_side": "right", "d_side": "left", "label": "定时扫描\n[D≤T_urgent]", "l_pos": (417, 83)},
                {"src": "s3", "dst": "s4", "s_side": "right", "d_side": "left", "label": "定时扫描\n[D < 0]", "l_pos": (601, 83)},
                # 超期自循环
                {"src": "s4", "dst": "s4", "s_side": "top", "d_side": "top", "s_off": -22, "d_off": 22, "pts": [(670, 52), (714, 52)], "label": "每日定时[N_over++]", "l_pos": (692, 46)},
                # 任意在库(正常/接近临期/临期) -> 已消耗
                {"src": "s1", "dst": "s5", "s_side": "bottom", "d_side": "left", "s_off": -18, "pts": [(127, 270)], "label": "全部用完", "l_pos": (96, 212)},
                {"src": "s2", "dst": "s5", "s_side": "bottom", "d_side": "top", "s_off": -26, "d_off": -10, "pts": [(299, 178), (245, 178)], "label": "消耗完", "l_pos": (254, 212)},
                {"src": "s3", "dst": "s5", "s_side": "bottom", "d_side": "top", "s_off": -26, "d_off": 36, "pts": [(484, 194), (291, 194)], "label": "临期挽救消耗", "l_pos": (388, 187)},
                # 任意在库(正常/接近临期/临期/超期) -> 已丢弃
                {"src": "s1", "dst": "s6", "s_side": "bottom", "d_side": "top", "s_off": 20, "d_off": -56, "pts": [(165, 224), (489, 224)], "label": "提前变质/损坏丢弃", "l_pos": (412, 238)},
                {"src": "s2", "dst": "s6", "s_side": "bottom", "d_side": "top", "s_off": 26, "d_off": -34, "pts": [(351, 212), (511, 212)]},
                {"src": "s3", "dst": "s6", "s_side": "bottom", "d_side": "top", "s_off": 24, "d_off": -10, "label": "变质丢弃", "l_pos": (562, 196)},
                {"src": "s4", "dst": "s6", "s_side": "bottom", "d_side": "top", "d_off": 48, "pts": [(692, 206), (593, 206)], "label": "确认抛弃/丢弃", "l_pos": (648, 198)},
                # 终态到结束
                {"src": "s5", "dst": "en", "s_side": "bottom", "d_side": "bottom", "pts": [(255, 314), (720, 314)]},
                {"src": "s6", "dst": "en", "s_side": "right", "d_side": "left"},
            ],
        },
        "state_preentry": {
            "title": "PreEntryItem（预录入条目）防幻觉校验与分流状态图",
            "width": 760,
            "height": 265,
            "states": [
                {"id": "st", "kind": "start", "x": 36, "y": 130},
                {"id": "s1", "kind": "state", "x": 135, "y": 130, "w": 116, "h": 54, "name": "待校验分类", "sub": "账单同步/小票识别"},
                {"id": "s2", "kind": "state", "x": 325, "y": 76, "w": 146, "h": 54, "name": "待人工复核(标黄)", "sub": "Iter 2 置信度<0.85/未命中", "fill": "#fefce8"},
                {"id": "s3", "kind": "state", "x": 325, "y": 184, "w": 146, "h": 50, "name": "待用户确认", "sub": "已自动标食材/日用品"},
                {"id": "s4", "kind": "state", "x": 578, "y": 64, "w": 162, "h": 42, "name": "已入冰箱 + 记食品账", "fill": "#f0fdf4"},
                {"id": "s5", "kind": "state", "x": 578, "y": 134, "w": 162, "h": 42, "name": "剔除冰箱 · 仅记日用账", "fill": "#eff6ff"},
                {"id": "s6", "kind": "state", "x": 578, "y": 204, "w": 162, "h": 42, "name": "已删除（误识别/找零）", "fill": "#f1f5f9"},
                {"id": "en", "kind": "end", "x": 718, "y": 134},
            ],
            "transitions": [
                {"src": "st", "dst": "s1", "s_side": "right", "d_side": "left"},
                {"src": "s1", "dst": "s2", "s_side": "top", "d_side": "left", "pts": [(135, 76)], "label": "[Iter 2 低置信/偏差>5%]", "l_pos": (196, 68)},
                {"src": "s1", "dst": "s3", "s_side": "bottom", "d_side": "left", "pts": [(135, 184)], "label": "[校验通过]", "l_pos": (195, 177)},
                {"src": "s2", "dst": "s3", "s_side": "bottom", "d_side": "top", "label": "人工修正", "l_pos": (356, 134)},
                {"src": "s3", "dst": "s4", "s_side": "right", "d_side": "left", "s_off": -12, "pts": [(432, 172), (432, 64)], "label": "[生鲜食材]", "l_pos": (458, 54)},
                {"src": "s3", "dst": "s5", "s_side": "right", "d_side": "left", "pts": [(450, 184), (450, 134)], "label": "[餐巾纸等]", "l_pos": (470, 124)},
                {"src": "s3", "dst": "s6", "s_side": "right", "d_side": "left", "s_off": 12, "pts": [(450, 196), (450, 204)], "label": "用户删除", "l_pos": (466, 218)},
                {"src": "s4", "dst": "en", "s_side": "right", "d_side": "top", "pts": [(718, 64)]},
                {"src": "s5", "dst": "en", "s_side": "right", "d_side": "left"},
                {"src": "s6", "dst": "en", "s_side": "right", "d_side": "bottom", "pts": [(718, 204)]},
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
            "width": 700,
            "height": 205,
            "states": [
                {"id": "st", "kind": "start", "x": 38, "y": 98},
                {"id": "s1", "kind": "state", "x": 185, "y": 98, "w": 168, "h": 56, "name": "待采购", "sub": "选菜拆解/手动添加\n叠加耗速与减量提示", "fill": "#fefce8"},
                {"id": "s2", "kind": "state", "x": 405, "y": 98, "w": 140, "h": 52, "name": "已购待入库", "sub": "超市离线勾选已买到", "fill": "#eff6ff"},
                {"id": "s3", "kind": "state", "x": 595, "y": 66, "w": 118, "h": 44, "name": "已转入冰箱", "fill": "#f0fdf4"},
                {"id": "s4", "kind": "state", "x": 595, "y": 148, "w": 118, "h": 42, "name": "已移除", "fill": "#f1f5f9"},
                {"id": "en", "kind": "end", "x": 674, "y": 106},
            ],
            "transitions": [
                {"src": "st", "dst": "s1", "s_side": "right", "d_side": "left", "label": "加入清单", "l_pos": (74, 88)},
                {"src": "s1", "dst": "s2", "s_side": "right", "d_side": "left", "label": "勾选已买", "l_pos": (302, 88)},
                {"src": "s1", "dst": "s4", "s_side": "bottom", "d_side": "left", "pts": [(185, 148)], "label": "左滑删除", "l_pos": (360, 162)},
                {"src": "s2", "dst": "s3", "s_side": "right", "d_side": "left", "pts": [(495, 98), (495, 66)], "label": "一键入库", "l_pos": (508, 57)},
                {"src": "s3", "dst": "en", "s_side": "right", "d_side": "top", "pts": [(674, 66)]},
                {"src": "s4", "dst": "en", "s_side": "right", "d_side": "bottom", "pts": [(674, 148)]},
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
