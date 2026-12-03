# -*- coding: utf-8 -*-
"""
严格遵循 OMG UML 2.5 规范、同济《用例图（场景图）建模.pdf》讲义要求，
同时具备《旅途印济》极简黑白 Draw.io 高级质感：
1. 系统边界框严格包裹内部子系统与用例，人类 Actor 在边界左侧，外部系统 Actor 在边界右侧
2. 使用标准 UML 泛化关系（普通注册用户 --|> 游客）减少冗余交叉线，体现规范建模
3. 统一等宽居中堆叠的 UML Folder Package + 单列居中椭圆 + 极浅灰投影
4. 所有连线在椭圆底层绘制并精准止于椭圆边缘，绝不穿过任何用例文字
5. 自动保障同侧 Actor 最小垂直间距 >= 96px，绝不重叠
6. 同步输出 2.5x 超清 PNG（嵌入 LaTeX）+ 可自由拖拽编辑的 .drawio 文件
"""
import math
import html as html_lib
from pathlib import Path
from playwright.sync_api import sync_playwright

BASE = Path(__file__).resolve().parent.parent
FIG_DIR = BASE / "figures"
DRAWIO_DIR = BASE / "drawio"
PUML_DIR = BASE / "plantuml"
SVG_DIR = BASE / "svg"
TMP_DIR = BASE / ".cache_html"
for d in (FIG_DIR, DRAWIO_DIR, PUML_DIR, SVG_DIR, TMP_DIR):
    d.mkdir(parents=True, exist_ok=True)


def ellipse_edge(cx, cy, rx, ry, px, py):
    dx = px - cx
    dy = py - cy
    denom = math.hypot(dx / rx, dy / ry)
    if denom < 1e-6:
        return cx, cy
    t = 1.0 / denom
    return cx + t * dx, cy + t * dy


def actor_anchor(ax, ay, tx, ty):
    dx = tx - ax
    dy = ty - ay
    offset_x = 24 if dx >= 0 else -24
    offset_y = max(-14, min(14, dy * 0.05))
    return ax + offset_x, ay + offset_y


def spread_actors(items, min_gap=98, top_bound=65, bot_bound=None):
    """确保同侧 Actor 垂直间距 >= min_gap，绝不重叠"""
    if not items:
        return []
    # items: list of [id, label, target_y]
    sorted_items = sorted(items, key=lambda x: x[2])
    ys = [x[2] for x in sorted_items]
    for i in range(1, len(ys)):
        if ys[i] - ys[i - 1] < min_gap:
            ys[i] = ys[i - 1] + min_gap
    if bot_bound is not None and ys[-1] > bot_bound:
        shift = ys[-1] - bot_bound
        ys = [y - shift for y in ys]
        for i in range(len(ys) - 2, -1, -1):
            if ys[i + 1] - ys[i] < min_gap:
                ys[i] = ys[i + 1] - min_gap
    if ys[0] < top_bound:
        shift = top_bound - ys[0]
        ys = [y + shift for y in ys]
    return [(sorted_items[i][0], sorted_items[i][1], ys[i]) for i in range(len(sorted_items))]


def build_diagram(spec):
    W = spec.get("width", 800)
    pkg_w = spec.get("pkg_w", 350)
    sys_pad_x = 26
    sys_w = pkg_w + 2 * sys_pad_x
    sys_x = (W - sys_w) / 2.0
    pkg_x = sys_x + sys_pad_x
    pkg_cx = pkg_x + pkg_w / 2.0
    left_x = spec.get("left_x", sys_x / 2.0)
    right_x = spec.get("right_x", W - sys_x / 2.0)

    title = spec["title"]
    packages = spec["packages"]
    left_actors_raw = spec["left_actors"]
    right_actors_raw = spec["right_actors"]
    edges = spec["edges"]
    uc_gap = spec.get("uc_gap", 14)

    # 1. 排版 Package 与内部用例椭圆
    sys_top = 18
    cur_y = sys_top + 56  # 系统边界标题下方留足空间给第一个 folder tab
    pkg_rects = []
    uc_pos = {}

    for pkg in packages:
        ucs = pkg["usecases"]
        tab_h = 15
        top_pad = 44
        uc_ry = 20
        bot_pad = 18
        n = len(ucs)
        content_h = n * (2 * uc_ry) + max(0, n - 1) * uc_gap
        body_h = max(116, top_pad + content_h + bot_pad)
        # 如果是单子系统图且同侧有 3 个 Actor，适当撑高画布让 Actor 舒展不拥挤
        if len(packages) == 1 and max(len(left_actors_raw), len(right_actors_raw)) >= 3:
            body_h = max(body_h, 280)

        start_uc_y = cur_y + top_pad + ((body_h - top_pad - bot_pad) - content_h) / 2.0 + uc_ry

        pkg_rects.append({
            "name": pkg["name"],
            "x": pkg_x,
            "y": cur_y,
            "w": pkg_w,
            "h": body_h,
            "tab_w": 116,
            "tab_h": tab_h,
        })

        for idx, (uid, ulabel, urx) in enumerate(ucs):
            uy = start_uc_y + idx * (2 * uc_ry + uc_gap)
            uc_pos[uid] = (pkg_cx, uy, urx, uc_ry, ulabel)

        cur_y += body_h + 28

    sys_h = (cur_y - 10) - sys_top
    H = int(sys_top + sys_h + 22)

    # 2. 解析并防重叠排布左右 Actor
    def resolve_y(y_spec):
        if isinstance(y_spec, (int, float)):
            return float(y_spec)
        if isinstance(y_spec, str) and y_spec in uc_pos:
            return uc_pos[y_spec][1]
        if isinstance(y_spec, tuple):
            return sum(uc_pos[k][1] for k in y_spec) / len(y_spec)
        return H / 2.0

    left_resolved = [(aid, lbl, resolve_y(ys)) for aid, lbl, ys in left_actors_raw]
    right_resolved = [(aid, lbl, resolve_y(ys)) for aid, lbl, ys in right_actors_raw]

    left_spread = spread_actors(left_resolved, min_gap=104, top_bound=62, bot_bound=H - 66)
    right_spread = spread_actors(right_resolved, min_gap=112, top_bound=70, bot_bound=H - 72)

    actor_pos = {}
    for aid, alabel, ay in left_spread:
        actor_pos[aid] = (left_x, ay, alabel, "left")
    for aid, alabel, ay in right_spread:
        actor_pos[aid] = (right_x, ay, alabel, "right")

    # 3. 拼装 SVG：严格层级 -> 白底 -> 系统边界框 -> Package -> 连线(底层!) -> 白底椭圆(盖住经过的线!) -> 火柴人
    svg = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
        '<defs>',
        '  <filter id="shadow" x="-5%" y="-5%" width="115%" height="115%">',
        '    <feDropShadow dx="3" dy="3" stdDeviation="0" flood-color="#e5e7eb" flood-opacity="1"/>',
        '  </filter>',
        '  <marker id="gen-arrow" viewBox="0 0 14 14" refX="13" refY="7" markerWidth="11" markerHeight="11" orient="auto">',
        '    <path d="M 1 1.5 L 13 7 L 1 12.5 Z" fill="#ffffff" stroke="#1f2937" stroke-width="1.3"/>',
        '  </marker>',
        '</defs>',
        f'<rect x="0" y="0" width="{W}" height="{H}" fill="#ffffff"/>',
        # 标准 UML 系统边界框（只包住内部子系统与用例，Actor 全部位于边界之外！）
        f'<rect x="{sys_x:.1f}" y="{sys_top}" width="{sys_w:.1f}" height="{sys_h:.1f}" fill="#fcfcfd" stroke="#1f2937" stroke-width="1.4"/>',
        f'<text x="{pkg_cx:.1f}" y="{sys_top + 25}" text-anchor="middle" font-family="Microsoft YaHei, PingFang SC, SimHei, sans-serif" font-size="14.5" font-weight="700" fill="#111827">{html_lib.escape(title)}</text>',
    ]

    # 画 Package（带极浅灰投影 + 左上角 tab）
    for pr in pkg_rects:
        x, y, w, h, tw, th = pr["x"], pr["y"], pr["w"], pr["h"], pr["tab_w"], pr["tab_h"]
        svg.append(
            f'<rect x="{x:.1f}" y="{y - th:.1f}" width="{tw}" height="{th}" fill="#ffffff" stroke="#1f2937" stroke-width="1.2"/>'
        )
        svg.append(
            f'<rect x="{x:.1f}" y="{y:.1f}" width="{w}" height="{h}" fill="#ffffff" stroke="#1f2937" stroke-width="1.2" filter="url(#shadow)"/>'
        )
        svg.append(
            f'<text x="{x + w / 2:.1f}" y="{y + 24:.1f}" text-anchor="middle" font-family="Microsoft YaHei, PingFang SC, SimHei, sans-serif" font-size="13.5" font-weight="700" fill="#111827">{html_lib.escape(pr["name"])}</text>'
        )

    # 先画连线（在椭圆底层！这样任何斜线经过别的椭圆时都会被纯白椭圆自然遮挡，绝不穿过文字！）
    for src, dst, kind in edges:
        if kind == "gen":
            x1, y1, _, _ = actor_pos[src]
            x2, y2, _, _ = actor_pos[dst]
            if y1 > y2:
                sy, ey = y1 - 36, y2 + 48
            else:
                sy, ey = y1 + 48, y2 - 36
            svg.append(
                f'<line x1="{x1:.1f}" y1="{sy:.1f}" x2="{x2:.1f}" y2="{ey:.1f}" stroke="#1f2937" stroke-width="1.25" marker-end="url(#gen-arrow)"/>'
            )
        else:
            ax, ay, _, _ = actor_pos[src]
            cx, cy, rx, ry, _ = uc_pos[dst]
            sx, sy = actor_anchor(ax, ay, cx, cy)
            ex, ey = ellipse_edge(cx, cy, rx, ry, sx, sy)
            svg.append(
                f'<line x1="{sx:.1f}" y1="{sy:.1f}" x2="{ex:.1f}" y2="{ey:.1f}" stroke="#374151" stroke-width="1.1"/>'
            )

    # 后画纯白椭圆（带投影，干净遮挡底层斜线）
    for uid, (cx, cy, rx, ry, ulabel) in uc_pos.items():
        svg.append(
            f'<ellipse cx="{cx:.1f}" cy="{cy:.1f}" rx="{rx}" ry="{ry}" fill="#ffffff" stroke="#1f2937" stroke-width="1.2" filter="url(#shadow)"/>'
        )
        svg.append(
            f'<text x="{cx:.1f}" y="{cy + 4.5:.1f}" text-anchor="middle" font-family="Microsoft YaHei, PingFang SC, SimHei, sans-serif" font-size="12.5" font-weight="600" fill="#111827">{html_lib.escape(ulabel)}</text>'
        )

    # 画左右边界外的火柴人 Actor
    for aid, (ax, ay, alabel, _) in actor_pos.items():
        svg.append(f'<g transform="translate({ax:.1f},{ay:.1f})">')
        svg.append('  <circle cx="0" cy="-22" r="9" fill="#ffffff" stroke="#1f2937" stroke-width="1.2"/>')
        svg.append('  <line x1="0" y1="-13" x2="0" y2="8" stroke="#1f2937" stroke-width="1.2"/>')
        svg.append('  <line x1="-13" y1="-5" x2="13" y2="-5" stroke="#1f2937" stroke-width="1.2"/>')
        svg.append('  <line x1="0" y1="8" x2="-11" y2="24" stroke="#1f2937" stroke-width="1.2"/>')
        svg.append('  <line x1="0" y1="8" x2="11" y2="24" stroke="#1f2937" stroke-width="1.2"/>')
        lines = alabel.split("\n")
        for li, line_txt in enumerate(lines):
            fsize = "12.5" if li == 0 else "10.5"
            fweight = "700" if li == 0 else "400"
            fcolor = "#111827" if li == 0 else "#4b5563"
            svg.append(
                f'  <text x="0" y="{41 + li * 15}" text-anchor="middle" font-family="Microsoft YaHei, PingFang SC, SimHei, sans-serif" font-size="{fsize}" font-weight="{fweight}" fill="{fcolor}">{html_lib.escape(line_txt)}</text>'
            )
        svg.append("</g>")

    svg.append("</svg>")
    svg_text = "\n".join(svg)

    # 4. 同步生成可编辑 .drawio XML
    cells = [
        '<mxCell id="0"/>',
        '<mxCell id="1" parent="0"/>',
        f'<mxCell id="sys" value="{html_lib.escape(title)}" style="rounded=0;whiteSpace=wrap;html=1;verticalAlign=top;fillColor=#fcfcfd;strokeColor=#1f2937;fontStyle=1;fontSize=14;spacingTop=6;" vertex="1" parent="1"><mxGeometry x="{sys_x:.0f}" y="{sys_top}" width="{sys_w:.0f}" height="{sys_h:.0f}" as="geometry"/></mxCell>',
    ]
    for i, pr in enumerate(pkg_rects):
        cells.append(
            f'<mxCell id="pkg_{i}" value="{html_lib.escape(pr["name"])}" style="shape=folder;fontStyle=1;spacingTop=12;tabWidth=116;tabHeight=15;tabPosition=left;html=1;whiteSpace=wrap;verticalAlign=top;fillColor=#ffffff;strokeColor=#1f2937;shadow=1;fontSize=13;" vertex="1" parent="1">'
            f'<mxGeometry x="{pr["x"]:.0f}" y="{pr["y"] - pr["tab_h"]:.0f}" width="{pr["w"]}" height="{pr["h"] + pr["tab_h"]}" as="geometry"/></mxCell>'
        )
    for uid, (cx, cy, rx, ry, ulabel) in uc_pos.items():
        cells.append(
            f'<mxCell id="uc_{uid}" value="{html_lib.escape(ulabel)}" style="ellipse;whiteSpace=wrap;html=1;fillColor=#ffffff;strokeColor=#1f2937;shadow=1;fontStyle=1;fontSize=12;" vertex="1" parent="1">'
            f'<mxGeometry x="{cx - rx:.0f}" y="{cy - ry:.0f}" width="{rx * 2:.0f}" height="{ry * 2:.0f}" as="geometry"/></mxCell>'
        )
    for aid, (ax, ay, alabel, _) in actor_pos.items():
        val = html_lib.escape(alabel).replace("\n", "&lt;br&gt;")
        cells.append(
            f'<mxCell id="act_{aid}" value="{val}" style="shape=umlActor;verticalLabelPosition=bottom;verticalAlign=top;html=1;outlineConnect=0;fillColor=#ffffff;strokeColor=#1f2937;fontStyle=1;fontSize=12;" vertex="1" parent="1">'
            f'<mxGeometry x="{ax - 14:.0f}" y="{ay - 28:.0f}" width="28" height="54" as="geometry"/></mxCell>'
        )
    for ei, (src, dst, kind) in enumerate(edges):
        if kind == "gen":
            cells.append(
                f'<mxCell id="e_{ei}" style="endArrow=block;endFill=0;endSize=10;html=1;strokeColor=#1f2937;" edge="1" parent="1" source="act_{src}" target="act_{dst}"><mxGeometry relative="1" as="geometry"/></mxCell>'
            )
        else:
            cells.append(
                f'<mxCell id="e_{ei}" style="endArrow=none;html=1;strokeColor=#374151;" edge="1" parent="1" source="act_{src}" target="uc_{dst}"><mxGeometry relative="1" as="geometry"/></mxCell>'
            )

    drawio_xml = (
        '<mxfile host="app.diagrams.net"><diagram name="UML Use Case" id="uc1">'
        f'<mxGraphModel dx="{W}" dy="{H}" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" arrows="1" fold="1" page="1" pageScale="1" pageWidth="{W}" pageHeight="{H}">'
        "<root>\n  " + "\n  ".join(cells) + "\n</root></mxGraphModel></diagram></mxfile>"
    )
    return svg_text, drawio_xml, W, H


DIAGRAMS = [
    {
        "name": "uc_iter1_overview",
        "title": "鲜厨管家微信小程序（Iteration 1）",
        "width": 840,
        "pkg_w": 350,
        "uc_gap": 12,
        "packages": [
            {
                "name": "用户与权限管理子系统",
                "usecases": [
                    ("uc03", "风控、系统参数与字典管理", 110),
                    ("uc01", "注册与账号登录", 84),
                    ("uc02", "居家人数与偏好设置", 96),
                ],
            },
            {
                "name": "冰箱库存与临期预警子系统",
                "usecases": [
                    ("uc06", "临期动态状态迁移与提醒", 108),
                    ("uc04", "食材入库与消耗管理", 96),
                    ("uc05", "账单同步与预录入过滤", 104),
                ],
            },
            {
                "name": "菜谱规划与采购清单子系统",
                "usecases": [
                    ("uc07", "按食材匹配菜谱", 86),
                    ("uc08", "买前选菜与采购清单管理", 108),
                ],
            },
            {
                "name": "消费损耗分析与菜谱社区子系统",
                "usecases": [
                    ("uc10", "月度饮食消费与损耗报告", 108),
                    ("uc11a", "浏览公开菜谱与保鲜常识", 108),
                    ("uc12", "公开菜谱上架与精选管理", 108),
                ],
            },
        ],
        "left_actors": [
            ("admin", "系统管理员", "uc03"),
            ("guest", "游客", "uc01"),
            ("user", "普通注册用户", ("uc04", "uc07")),
            ("mod", "内容管理员", "uc12"),
        ],
        "right_actors": [
            ("wx", "微信认证/消息接口\n«external»", ("uc01", "uc06")),
            ("mock", "条码/支付账单接口\n«Mock»", "uc05"),
        ],
        "edges": [
            ("admin", "uc03", "assoc"),
            ("guest", "uc01", "assoc"),
            ("guest", "uc11a", "assoc"),
            ("user", "guest", "gen"),
            ("user", "uc02", "assoc"),
            ("user", "uc06", "assoc"),
            ("user", "uc04", "assoc"),
            ("user", "uc05", "assoc"),
            ("user", "uc07", "assoc"),
            ("user", "uc08", "assoc"),
            ("user", "uc10", "assoc"),
            ("mod", "uc12", "assoc"),
            ("wx", "uc01", "assoc"),
            ("wx", "uc06", "assoc"),
            ("mock", "uc05", "assoc"),
        ],
    },
    {
        "name": "uc_iter2_overview",
        "title": "鲜厨管家微信小程序（Iteration 2）",
        "width": 840,
        "pkg_w": 350,
        "uc_gap": 12,
        "packages": [
            {
                "name": "用户与权限管理子系统",
                "usecases": [
                    ("uc03", "风控、系统参数与字典管理", 110),
                    ("uc01", "注册与账号登录", 84),
                    ("uc02", "居家人数与偏好设置", 96),
                ],
            },
            {
                "name": "冰箱库存与临期预警子系统",
                "usecases": [
                    ("uc06", "临期动态状态迁移与提醒", 108),
                    ("uc04", "食材入库与消耗管理", 96),
                    ("uc05", "小票识别/账单预录入过滤", 112),
                ],
            },
            {
                "name": "菜谱规划与采购清单子系统",
                "usecases": [
                    ("uc07", "按食材匹配菜谱", 86),
                    ("uc08", "买前选菜与采购清单管理", 108),
                    ("uc09", "AI 临期配菜与方案留存", 106),
                ],
            },
            {
                "name": "消费损耗分析与菜谱社区子系统",
                "usecases": [
                    ("uc10", "月度饮食消费与损耗报告", 108),
                    ("uc11b", "收藏与发布菜谱帖", 92),
                    ("uc11a", "浏览公开菜谱与保鲜常识", 108),
                    ("uc12", "菜谱审核与举报处理", 96),
                ],
            },
        ],
        "left_actors": [
            ("admin", "系统管理员", "uc03"),
            ("guest", "游客", "uc01"),
            ("user", "普通注册用户", ("uc04", "uc07")),
            ("mod", "内容管理员", "uc12"),
        ],
        "right_actors": [
            ("wx", "微信认证/消息接口\n«external»", ("uc01", "uc06")),
            ("mock", "条码/支付账单接口\n«Mock»", "uc04"),
            ("llm", "大语言模型接口\n«Mock/API»", ("uc07", "uc09")),
        ],
        "edges": [
            ("admin", "uc03", "assoc"),
            ("guest", "uc01", "assoc"),
            ("guest", "uc11a", "assoc"),
            ("user", "guest", "gen"),
            ("user", "uc02", "assoc"),
            ("user", "uc06", "assoc"),
            ("user", "uc04", "assoc"),
            ("user", "uc05", "assoc"),
            ("user", "uc07", "assoc"),
            ("user", "uc08", "assoc"),
            ("user", "uc09", "assoc"),
            ("user", "uc10", "assoc"),
            ("user", "uc11b", "assoc"),
            ("mod", "uc12", "assoc"),
            ("wx", "uc01", "assoc"),
            ("wx", "uc06", "assoc"),
            ("mock", "uc05", "assoc"),
            ("llm", "uc05", "assoc"),
            ("llm", "uc09", "assoc"),
        ],
    },
    {
        "name": "uc_sub1_user",
        "title": "鲜厨管家微信小程序",
        "width": 760,
        "pkg_w": 340,
        "uc_gap": 34,
        "packages": [
            {
                "name": "用户与权限管理子系统",
                "usecases": [
                    ("uc01", "注册与账号登录", 88),
                    ("uc02", "居家人数与饮食偏好设置", 108),
                    ("uc03", "风控、系统参数与字典管理", 114),
                ],
            }
        ],
        "left_actors": [
            ("guest", "游客", "uc01"),
            ("user", "普通注册用户", "uc02"),
            ("admin", "系统管理员", "uc03"),
        ],
        "right_actors": [
            ("wx", "微信认证接口\n«external»", "uc01"),
        ],
        "edges": [
            ("guest", "uc01", "assoc"),
            ("user", "guest", "gen"),
            ("user", "uc02", "assoc"),
            ("admin", "uc03", "assoc"),
            ("wx", "uc01", "assoc"),
        ],
    },
    {
        "name": "uc_sub2_fridge",
        "title": "鲜厨管家微信小程序",
        "width": 780,
        "pkg_w": 350,
        "uc_gap": 28,
        "packages": [
            {
                "name": "冰箱库存与临期预警子系统",
                "usecases": [
                    ("uc06", "临期动态状态迁移与提醒", 112),
                    ("uc04", "食材入库与消耗状态管理", 108),
                    ("uc05", "小票/账单智能识别与预录入", 116),
                ],
            }
        ],
        "left_actors": [
            ("user", "普通注册用户", "uc04"),
        ],
        "right_actors": [
            ("wxm", "微信订阅消息接口\n«external»", "uc06"),
            ("mock", "条码/支付账单接口\n«Mock»", "uc04"),
            ("llm", "大语言模型接口\n«Iter 2 Mock/API»", "uc05"),
        ],
        "edges": [
            ("user", "uc06", "assoc"),
            ("user", "uc04", "assoc"),
            ("user", "uc05", "assoc"),
            ("wxm", "uc06", "assoc"),
            ("mock", "uc05", "assoc"),
            ("llm", "uc05", "assoc"),
        ],
    },
    {
        "name": "uc_sub3_recipe",
        "title": "鲜厨管家微信小程序",
        "width": 760,
        "pkg_w": 340,
        "uc_gap": 24,
        "packages": [
            {
                "name": "菜谱规划与采购清单子系统",
                "usecases": [
                    ("uc07", "按现有/临期食材匹配菜谱", 108),
                    ("uc08", "买前选菜与采购清单管理", 110),
                    ("uc09", "AI 临期配菜与留存（Iter 2）", 114),
                ],
            }
        ],
        "left_actors": [
            ("user", "普通注册用户", "uc08"),
        ],
        "right_actors": [
            ("llm", "大语言模型接口\n«Mock/API»", "uc09"),
        ],
        "edges": [
            ("user", "uc07", "assoc"),
            ("user", "uc08", "assoc"),
            ("user", "uc09", "assoc"),
            ("llm", "uc09", "assoc"),
        ],
    },
    {
        "name": "uc_sub4_analysis",
        "title": "鲜厨管家微信小程序",
        "width": 780,
        "pkg_w": 350,
        "uc_gap": 26,
        "packages": [
            {
                "name": "消费损耗分析与菜谱社区子系统",
                "usecases": [
                    ("uc11a", "浏览公开菜谱与保鲜常识", 108),
                    ("uc10", "月度饮食消费与损耗报告", 110),
                    ("uc11b", "收藏与发布菜谱帖（Iter 2）", 112),
                    ("uc12", "菜谱审核与举报处理", 108),
                ],
            }
        ],
        "left_actors": [
            ("guest", "游客", "uc11a"),
            ("user", "普通注册用户", ("uc10", "uc11b")),
            ("mod", "内容管理员", "uc12"),
        ],
        "right_actors": [],
        "edges": [
            ("guest", "uc11a", "assoc"),
            ("user", "guest", "gen"),
            ("user", "uc10", "assoc"),
            ("user", "uc11b", "assoc"),
            ("mod", "uc12", "assoc"),
        ],
    },
]


def main():
    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page(device_scale_factor=2.5)
        for spec in DIAGRAMS:
            svg_text, drawio_xml, w, h = build_diagram(spec)
            name = spec["name"]
            (DRAWIO_DIR / f"{name}.drawio").write_text(drawio_xml, encoding="utf-8")
            html_file = TMP_DIR / f"{name}.html"
            html_file.write_text(
                f'<!DOCTYPE html><html><body style="margin:0;padding:0;background:#fff;">{svg_text}</body></html>',
                encoding="utf-8",
            )
            page.set_viewport_size({"width": int(w), "height": int(h)})
            page.goto(html_file.as_uri(), wait_until="networkidle")
            page.screenshot(path=str(FIG_DIR / f"{name}.png"), full_page=True)
            print(f"Rendered {name}.png ({w}x{h} @2.5x) & {name}.drawio")
        browser.close()


if __name__ == "__main__":
    main()
