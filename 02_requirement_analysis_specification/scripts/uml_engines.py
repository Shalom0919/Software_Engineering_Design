# -*- coding: utf-8 -*-
"""
极简黑白 Draw.io 风格 UML 分析建模 SVG 引擎库：
支持 5 类标准 UML 2.5 图：
1) 活动图 (Activity Diagram)
2) 泳道图 (Swimlane Diagram)
3) 分析类图 (Class Diagram)
4) 状态图 (State Machine Diagram)
5) 时序图 (Sequence Diagram，支持 alt / opt / loop 组合片段)
"""
import html as hlib

FONT = "Microsoft YaHei, PingFang SC, SimHei, sans-serif"


def esc(s):
    return hlib.escape(str(s))


def est_width(s, fs=9.8):
    w = 0.0
    for ch in str(s):
        w += fs * (1.02 if ord(ch) > 127 else 0.56)
    return w


def svg_defs():
    return """<defs>
  <filter id="sh" x="-5%" y="-5%" width="115%" height="115%">
    <feDropShadow dx="2.5" dy="2.5" stdDeviation="0" flood-color="#e5e7eb" flood-opacity="1"/>
  </filter>
  <marker id="arr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7.5" markerHeight="7.5" orient="auto">
    <path d="M 0 1 L 9 5 L 0 9 L 2.2 5 Z" fill="#1f2937"/>
  </marker>
  <marker id="open-arr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto">
    <path d="M 1 1 L 9 5 L 1 9" fill="none" stroke="#1f2937" stroke-width="1.3"/>
  </marker>
  <marker id="gen-arr" viewBox="0 0 14 12" refX="13" refY="6" markerWidth="12" markerHeight="10" orient="auto">
    <path d="M 1 1 L 13 6 L 1 11 Z" fill="#ffffff" stroke="#1f2937" stroke-width="1.35"/>
  </marker>
  <marker id="gen-arr-amber" viewBox="0 0 14 12" refX="13" refY="6" markerWidth="12" markerHeight="10" orient="auto">
    <path d="M 1 1 L 13 6 L 1 11 Z" fill="#ffffff" stroke="#b45309" stroke-width="1.35"/>
  </marker>
  <marker id="open-arr-amber" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto">
    <path d="M 1 1 L 9 5 L 1 9" fill="none" stroke="#b45309" stroke-width="1.3"/>
  </marker>
  <marker id="comp-dia" viewBox="0 0 16 10" refX="0" refY="5" markerWidth="13" markerHeight="8.5" orient="auto">
    <path d="M 0 5 L 8 1 L 16 5 L 8 9 Z" fill="#1f2937" stroke="#1f2937" stroke-width="1.1"/>
  </marker>
  <marker id="comp-dia-amber" viewBox="0 0 16 10" refX="0" refY="5" markerWidth="13" markerHeight="8.5" orient="auto">
    <path d="M 0 5 L 8 1 L 16 5 L 8 9 Z" fill="#b45309" stroke="#b45309" stroke-width="1.1"/>
  </marker>
  <marker id="aggr-dia" viewBox="0 0 16 10" refX="0" refY="5" markerWidth="13" markerHeight="8.5" orient="auto">
    <path d="M 0 5 L 8 1 L 16 5 L 8 9 Z" fill="#ffffff" stroke="#1f2937" stroke-width="1.25"/>
  </marker>
</defs>"""


# ============================================================
# 1. 活动图 / 泳道图 通用渲染引擎
# ============================================================
def render_activity_or_swimlane(spec):
    """
    spec:
      width, height (optional, auto-computed from nodes)
      lanes: None (活动图) 或 [("泳道名", x0, x1), ...] (泳道图)
      nodes: list of dict:
        id, kind ('start'|'end'|'action'|'decision'), x, y, w, h, text
      edges: list of dict:
        src, dst, label='', points=None (list of (x,y) intermediate waypoints),
        src_side=None ('top'|'bottom'|'left'|'right'), dst_side=None,
        lx=None, ly=None (optional label offset)
    """
    lanes = spec.get("lanes")
    nodes = spec["nodes"]
    edges = spec["edges"]
    nmap = {n["id"]: n for n in nodes}

    if lanes:
        W = max(l[2] for l in lanes) + 18
        lane_top = 14
    else:
        max_x = max(n["x"] + n.get("w", 30) / 2 for n in nodes)
        W = spec.get("width", int(max_x + 56))
        lane_top = 14

    node_max_y = max(n["y"] + n.get("h", 30) / 2 for n in nodes)
    edge_max_y = max((py for e in edges for _, py in (e.get("points") or [])), default=0)
    max_y = max(node_max_y, edge_max_y + 10)
    H = spec.get("height", int(max_y + 34))

    svg = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
        svg_defs(),
        f'<rect x="0" y="0" width="{W}" height="{H}" fill="#ffffff"/>',
    ]

    # 泳道框架
    if lanes:
        x_start = lanes[0][1]
        x_end = lanes[-1][2]
        hdr_h = 34
        svg.append(
            f'<rect x="{x_start}" y="{lane_top}" width="{x_end - x_start}" height="{H - lane_top - 14}" '
            f'fill="#ffffff" stroke="#1f2937" stroke-width="1.3"/>'
        )
        svg.append(
            f'<rect x="{x_start}" y="{lane_top}" width="{x_end - x_start}" height="{hdr_h}" '
            f'fill="#f8fafc" stroke="#1f2937" stroke-width="1.2"/>'
        )
        for i, (lname, lx0, lx1) in enumerate(lanes):
            if i > 0:
                svg.append(
                    f'<line x1="{lx0}" y1="{lane_top}" x2="{lx0}" y2="{H - 14}" stroke="#374151" stroke-width="1.1"/>'
                )
            lines = lname.split("\n")
            if len(lines) == 1:
                svg.append(
                    f'<text x="{(lx0 + lx1)/2:.1f}" y="{lane_top + 21}" text-anchor="middle" '
                    f'font-family="{FONT}" font-size="11.5" font-weight="700" fill="#111827">{esc(lname)}</text>'
                )
            else:
                svg.append(
                    f'<text x="{(lx0 + lx1)/2:.1f}" y="{lane_top + 14}" text-anchor="middle" '
                    f'font-family="{FONT}" font-size="10.5" font-weight="700" fill="#111827">{esc(lines[0])}</text>'
                )
                svg.append(
                    f'<text x="{(lx0 + lx1)/2:.1f}" y="{lane_top + 28}" text-anchor="middle" '
                    f'font-family="{FONT}" font-size="9.5" fill="#4b5563">{esc(lines[1])}</text>'
                )

    def port(node, side, off=0.0):
        x, y = node["x"], node["y"]
        k = node["kind"]
        if k in ("start", "end"):
            r = 10 if k == "start" else 12
            if side == "top":
                return x + off, y - r
            if side == "bottom":
                return x + off, y + r
            if side == "left":
                return x - r, y + off
            return x + r, y + off
        w = node.get("w", 120)
        h = node.get("h", 32)
        if k == "decision":
            w = node.get("w", 28)
            h = node.get("h", 24)
        if side == "top":
            return x + off, y - h / 2
        if side == "bottom":
            return x + off, y + h / 2
        if side == "left":
            return x - w / 2, y + off
        return x + w / 2, y + off

    # 连线
    for e in edges:
        s = nmap[e["src"]]
        d = nmap[e["dst"]]
        ss = e.get("src_side")
        ds = e.get("dst_side")
        if not ss or not ds:
            dx = d["x"] - s["x"]
            dy = d["y"] - s["y"]
            if abs(dy) >= abs(dx) * 0.6:
                ss = ss or ("bottom" if dy >= 0 else "top")
                ds = ds or ("top" if dy >= 0 else "bottom")
            else:
                ss = ss or ("right" if dx >= 0 else "left")
                ds = ds or ("left" if dx >= 0 else "right")
        p0 = port(s, ss, e.get("s_off", 0.0))
        p1 = port(d, ds, e.get("d_off", 0.0))
        pts = [p0] + list(e.get("points") or []) + [p1]
        d_str = "M " + " L ".join(f"{px:.1f} {py:.1f}" for px, py in pts)
        svg.append(f'<path d="{d_str}" fill="none" stroke="#1f2937" stroke-width="1.15" marker-end="url(#arr)"/>')
        lbl = e.get("label", "")
        if lbl:
            if e.get("lx") is not None and e.get("ly") is not None:
                mx, my = e["lx"], e["ly"]
            else:
                mid_i = len(pts) // 2
                mx = (pts[mid_i - 1][0] + pts[mid_i][0]) / 2.0
                my = (pts[mid_i - 1][1] + pts[mid_i][1]) / 2.0 - 4
            bw = est_width(lbl, 9.8) + 8
            svg.append(
                f'<rect x="{mx - bw/2:.1f}" y="{my - 10.5:.1f}" width="{bw:.1f}" height="14" rx="2" fill="#ffffff" fill-opacity="0.92"/>'
            )
            svg.append(
                f'<text x="{mx:.1f}" y="{my:.1f}" text-anchor="middle" font-family="{FONT}" font-size="9.8" fill="#374151">{esc(lbl)}</text>'
            )

    # 节点
    for n in nodes:
        x, y, k = n["x"], n["y"], n["kind"]
        if k == "start":
            svg.append(f'<circle cx="{x}" cy="{y}" r="8.5" fill="#111827"/>')
        elif k == "end":
            svg.append(f'<circle cx="{x}" cy="{y}" r="11" fill="#ffffff" stroke="#111827" stroke-width="1.4"/>')
            svg.append(f'<circle cx="{x}" cy="{y}" r="6.5" fill="#111827"/>')
        elif k == "decision":
            w = n.get("w", 28) / 2.0
            h = n.get("h", 24) / 2.0
            pts = f"{x},{y-h} {x+w},{y} {x},{y+h} {x-w},{y}"
            svg.append(f'<polygon points="{pts}" fill="#ffffff" stroke="#1f2937" stroke-width="1.2" filter="url(#sh)"/>')
        elif k == "action":
            w = n.get("w", 136)
            h = n.get("h", 34)
            fill = n.get("fill", "#ffffff")
            svg.append(
                f'<rect x="{x - w/2:.1f}" y="{y - h/2:.1f}" width="{w}" height="{h}" rx="7" '
                f'fill="{fill}" stroke="#1f2937" stroke-width="1.2" filter="url(#sh)"/>'
            )
            lines = n["text"].split("\n")
            if len(lines) == 1:
                svg.append(
                    f'<text x="{x:.1f}" y="{y + 4:.1f}" text-anchor="middle" font-family="{FONT}" font-size="11" fill="#111827">{esc(lines[0])}</text>'
                )
            else:
                start_y = y - (len(lines) - 1) * 7 + 4
                for li, line in enumerate(lines):
                    svg.append(
                        f'<text x="{x:.1f}" y="{start_y + li * 14:.1f}" text-anchor="middle" font-family="{FONT}" font-size="10.5" fill="#111827">{esc(line)}</text>'
                    )

    svg.append("</svg>")
    return "\n".join(svg), int(W), int(H)


# ============================================================
# 2. 标准 UML 2.5 分析类图渲染引擎
# ============================================================
def render_class_diagram(spec):
    W = spec["width"]
    H = spec["height"]
    classes = spec["classes"]
    rels = spec["rels"]
    cmap = {}

    svg = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
        svg_defs(),
        f'<rect x="0" y="0" width="{W}" height="{H}" fill="#ffffff"/>',
        f'<rect x="6" y="6" width="{W - 12}" height="{H - 12}" fill="#ffffff" stroke="#cbd5e1" stroke-width="1"/>',
    ]

    # 先算每个类框的高度（支持 stereotype 构造型行）
    line_h = spec.get("line_h", 14.5)
    for c in classes:
        has_stereo = bool(c.get("stereo"))
        hdr_h = 38 if has_stereo else 26
        attr_h = max(14, len(c["attrs"]) * line_h + 10) if c["attrs"] else 14
        meth_h = max(14, len(c["methods"]) * line_h + 10) if c["methods"] else 14
        c["_h"] = hdr_h + attr_h + meth_h
        c["_hdr_h"] = hdr_h
        c["_attr_h"] = attr_h
        cmap[c["id"]] = c

    def cport(c, side, offset=0.0):
        x, y, w, h = c["x"], c["y"], c["w"], c["_h"]
        if side == "top":
            return x + w / 2 + offset, y
        if side == "bottom":
            return x + w / 2 + offset, y + h
        if side == "left":
            return x, y + h / 2 + offset
        return x + w, y + h / 2 + offset

    # 1) 先画类框（路线严格走外部通道，确保组合菱形/泛化空心三角与多重性标签清晰不被阴影遮挡）
    for c in classes:
        x, y, w, h = c["x"], c["y"], c["w"], c["_h"]
        hdr_h, attr_h = c["_hdr_h"], c["_attr_h"]
        is_new = c.get("iter2", False)
        is_mod = c.get("iter2_mod", False)
        if is_new:
            hdr_bg = "#fef3c7"
            stroke = "#b45309"
        elif is_mod:
            hdr_bg = "#eff6ff"
            stroke = "#1d4ed8"
        else:
            hdr_bg = "#f8fafc"
            stroke = "#1f2937"
        svg.append(
            f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="#ffffff" stroke="{stroke}" stroke-width="1.25" filter="url(#sh)"/>'
        )
        svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{hdr_h}" fill="{hdr_bg}" stroke="{stroke}" stroke-width="1.25"/>')
        is_abs = c.get("abstract", False)
        fstyle = ' font-style="italic"' if is_abs else ""
        if c.get("stereo"):
            svg.append(
                f'<text x="{x + w/2:.1f}" y="{y + 14}" text-anchor="middle" font-family="Consolas, {FONT}" font-size="9.5" fill="#475569">«{esc(c["stereo"])}»</text>'
            )
            svg.append(
                f'<text x="{x + w/2:.1f}" y="{y + 30}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="700"{fstyle} fill="#0f172a">{esc(c["name"])}</text>'
            )
        else:
            svg.append(
                f'<text x="{x + w/2:.1f}" y="{y + 17.5}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="700"{fstyle} fill="#0f172a">{esc(c["name"])}</text>'
            )
        # 属性区
        ay = y + hdr_h + 14
        for a in c["attrs"]:
            svg.append(f'<text x="{x + 7}" y="{ay:.1f}" font-family="Consolas, {FONT}" font-size="9.6" fill="#1e293b">{esc(a)}</text>')
            ay += line_h
        # 分隔线
        div_y = y + hdr_h + attr_h
        svg.append(f'<line x1="{x}" y1="{div_y:.1f}" x2="{x + w}" y2="{div_y:.1f}" stroke="{stroke}" stroke-width="1"/>')
        # 方法区
        my = div_y + 14
        for m in c["methods"]:
            svg.append(f'<text x="{x + 7}" y="{my:.1f}" font-family="Consolas, {FONT}" font-size="9.6" fill="#1e293b">{esc(m)}</text>')
            my += line_h

    # 2) 再画 UML 2.5 标准关系连线、菱形/三角端标与多重性
    for r in rels:
        c1 = cmap[r["src"]]
        c2 = cmap[r["dst"]]
        p0 = cport(c1, r["s_side"], r.get("s_off", 0))
        p1 = cport(c2, r["d_side"], r.get("d_off", 0))
        pts = [p0] + list(r.get("pts") or []) + [p1]
        d_str = "M " + " L ".join(f"{px:.1f} {py:.1f}" for px, py in pts)
        kind = r.get("kind", "assoc")
        color = r.get("color", "#1f2937")
        is_amber = (color.lower() == "#b45309")
        dash = ' stroke-dasharray="5,3.5"' if kind in ("dep", "real") else ""
        m_start = ""
        m_end = ""
        if kind == "dep":
            m_end = f' marker-end="url(#{"open-arr-amber" if is_amber else "open-arr"})"'
        elif kind == "dir":
            m_end = f' marker-end="url(#{"open-arr-amber" if is_amber else "open-arr"})"'
        elif kind in ("gen", "real"):
            m_end = f' marker-end="url(#{"gen-arr-amber" if is_amber else "gen-arr"})"'
        elif kind == "comp":
            m_start = f' marker-start="url(#{"comp-dia-amber" if is_amber else "comp-dia"})"'
        elif kind == "aggr":
            m_start = ' marker-start="url(#aggr-dia)"'
        svg.append(f'<path d="{d_str}" fill="none" stroke="{color}" stroke-width="1.2"{dash}{m_start}{m_end}/>')

        def draw_mult(txt, pos):
            mx, my = pos
            bw = est_width(txt, 9.5) + 5
            svg.append(f'<rect x="{mx - bw/2:.1f}" y="{my - 9.5:.1f}" width="{bw:.1f}" height="12.5" rx="2" fill="#ffffff" fill-opacity="0.92"/>')
            svg.append(f'<text x="{mx:.1f}" y="{my:.1f}" text-anchor="middle" font-family="Consolas, {FONT}" font-size="9.5" font-weight="600" fill="#111827">{esc(txt)}</text>')

        if r.get("m1"):
            draw_mult(r["m1"], r["m1_pos"])
        if r.get("m2"):
            draw_mult(r["m2"], r["m2_pos"])
        if r.get("label"):
            lx, ly = r["l_pos"]
            bw = est_width(r["label"], 9.2) + 8
            svg.append(f'<rect x="{lx - bw/2:.1f}" y="{ly - 10:.1f}" width="{bw:.1f}" height="13.5" rx="2" fill="#ffffff" fill-opacity="0.92"/>')
            svg.append(f'<text x="{lx:.1f}" y="{ly:.1f}" text-anchor="middle" font-family="{FONT}" font-size="9.2" fill="#475569">{esc(r["label"])}</text>')

    # 3) 图例（标准 UML 2.5 关系图例 + Iter 2 颜色标识）
    if spec.get("show_uml_legend", True):
        ly = H - 30
        lx = 22
        svg.append(f'<rect x="14" y="{ly - 12}" width="{W - 28}" height="28" rx="3" fill="#f8fafc" stroke="#e2e8f0" stroke-width="1"/>')
        # 泛化
        svg.append(f'<line x1="{lx}" y1="{ly + 2}" x2="{lx + 34}" y2="{ly + 2}" stroke="#1f2937" stroke-width="1.2" marker-end="url(#gen-arr)"/>')
        svg.append(f'<text x="{lx + 42}" y="{ly + 6}" font-family="{FONT}" font-size="9.5" fill="#334155">泛化 (继承)</text>')
        lx += 120
        # 组合
        svg.append(f'<line x1="{lx}" y1="{ly + 2}" x2="{lx + 34}" y2="{ly + 2}" stroke="#1f2937" stroke-width="1.2" marker-start="url(#comp-dia)"/>')
        svg.append(f'<text x="{lx + 42}" y="{ly + 6}" font-family="{FONT}" font-size="9.5" fill="#334155">组合 (生命周期绑定)</text>')
        lx += 155
        # 聚合
        svg.append(f'<line x1="{lx}" y1="{ly + 2}" x2="{lx + 34}" y2="{ly + 2}" stroke="#1f2937" stroke-width="1.2" marker-start="url(#aggr-dia)"/>')
        svg.append(f'<text x="{lx + 42}" y="{ly + 6}" font-family="{FONT}" font-size="9.5" fill="#334155">聚合</text>')
        lx += 82
        # 关联
        svg.append(f'<line x1="{lx}" y1="{ly + 2}" x2="{lx + 34}" y2="{ly + 2}" stroke="#1f2937" stroke-width="1.2"/>')
        svg.append(f'<text x="{lx + 42}" y="{ly + 6}" font-family="{FONT}" font-size="9.5" fill="#334155">关联 (两端标多重性)</text>')
        lx += 155
        # 依赖
        svg.append(f'<line x1="{lx}" y1="{ly + 2}" x2="{lx + 34}" y2="{ly + 2}" stroke="#1f2937" stroke-width="1.2" stroke-dasharray="5,3.5" marker-end="url(#open-arr)"/>')
        svg.append(f'<text x="{lx + 42}" y="{ly + 6}" font-family="{FONT}" font-size="9.5" fill="#334155">依赖</text>')
        lx += 85
        if spec.get("show_iter2_legend"):
            # 实现
            svg.append(f'<line x1="{lx}" y1="{ly + 2}" x2="{lx + 34}" y2="{ly + 2}" stroke="#b45309" stroke-width="1.2" stroke-dasharray="5,3.5" marker-end="url(#gen-arr-amber)"/>')
            svg.append(f'<text x="{lx + 42}" y="{ly + 6}" font-family="{FONT}" font-size="9.5" fill="#92400e">接口实现</text>')
            lx += 102
            svg.append(f'<rect x="{lx}" y="{ly - 4}" width="13" height="11" fill="#fef3c7" stroke="#b45309" stroke-width="1.2"/>')
            svg.append(f'<text x="{lx + 18}" y="{ly + 6}" font-family="{FONT}" font-size="9.5" font-weight="600" fill="#92400e">Iter 2 新增类</text>')
            lx += 106
            svg.append(f'<rect x="{lx}" y="{ly - 4}" width="13" height="11" fill="#eff6ff" stroke="#1d4ed8" stroke-width="1.2"/>')
            svg.append(f'<text x="{lx + 18}" y="{ly + 6}" font-family="{FONT}" font-size="9.5" font-weight="600" fill="#1d4ed8">Iter 2 演进扩展类</text>')

    svg.append("</svg>")
    return "\n".join(svg), W, H


# ============================================================
# 3. 状态图渲染引擎
# ============================================================
def render_state_diagram(spec):
    W = spec["width"]
    H = spec["height"]
    title = spec["title"]
    states = spec["states"]
    trans = spec["transitions"]
    smap = {s["id"]: s for s in states}

    svg = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
        svg_defs(),
        f'<rect x="0" y="0" width="{W}" height="{H}" fill="#ffffff"/>',
        f'<rect x="10" y="10" width="{W - 20}" height="{H - 20}" fill="#ffffff" stroke="#1f2937" stroke-width="1.2"/>',
        f'<text x="24" y="32" font-family="{FONT}" font-size="12.5" font-weight="700" fill="#111827">{esc(title)}</text>',
    ]

    def sport(s, side, off=0):
        x, y = s["x"], s["y"]
        if s["kind"] == "start":
            r = 9
            return (x + r, y) if side == "right" else (x, y + r)
        if s["kind"] == "end":
            r = 12
            if side == "left":
                return x - r, y + off
            if side == "top":
                return x + off, y - r
            if side == "bottom":
                return x + off, y + r
            return x + r, y + off
        w, h = s["w"], s["h"]
        if side == "top":
            return x + off, y - h / 2
        if side == "bottom":
            return x + off, y + h / 2
        if side == "left":
            return x - w / 2, y + off
        return x + w / 2, y + off

    for t in trans:
        s1 = smap[t["src"]]
        s2 = smap[t["dst"]]
        p0 = sport(s1, t["s_side"], t.get("s_off", 0))
        p1 = sport(s2, t["d_side"], t.get("d_off", 0))
        pts = [p0] + list(t.get("pts") or []) + [p1]
        d_str = "M " + " L ".join(f"{px:.1f} {py:.1f}" for px, py in pts)
        svg.append(f'<path d="{d_str}" fill="none" stroke="#1f2937" stroke-width="1.15" marker-end="url(#open-arr)"/>')
        if t.get("label"):
            lx, ly = t["l_pos"]
            lines = t["label"].split("\n")
            bw = max(est_width(l, 9.5) for l in lines) + 8
            bh = len(lines) * 12.5 + 3
            svg.append(f'<rect x="{lx - bw/2:.1f}" y="{ly - 10:.1f}" width="{bw:.1f}" height="{bh:.1f}" rx="2" fill="#ffffff" fill-opacity="0.92"/>')
            for li, line in enumerate(lines):
                svg.append(f'<text x="{lx:.1f}" y="{ly + li*12.5:.1f}" text-anchor="middle" font-family="{FONT}" font-size="9.5" fill="#374151">{esc(line)}</text>')

    for s in states:
        x, y, k = s["x"], s["y"], s["kind"]
        if k == "start":
            svg.append(f'<circle cx="{x}" cy="{y}" r="9" fill="#111827"/>')
        elif k == "choice":
            svg.append(f'<path d="M {x} {y-10} l 13 10 -13 10 -13 -10 Z" fill="#fff" stroke="#1f2937" stroke-width="1.25"/>')
        elif k == "end":
            svg.append(f'<circle cx="{x}" cy="{y}" r="12" fill="#ffffff" stroke="#111827" stroke-width="1.4"/>')
            svg.append(f'<circle cx="{x}" cy="{y}" r="7" fill="#111827"/>')
        else:
            w, h = s["w"], s["h"]
            fill = s.get("fill", "#ffffff")
            svg.append(
                f'<rect x="{x - w/2:.1f}" y="{y - h/2:.1f}" width="{w}" height="{h}" rx="10" '
                f'fill="{fill}" stroke="#1f2937" stroke-width="1.25" filter="url(#sh)"/>'
            )
            if s.get("sub"):
                svg.append(f'<text x="{x}" y="{y - h/2 + 17:.1f}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="700" fill="#111827">{esc(s["name"])}</text>')
                svg.append(f'<line x1="{x - w/2:.1f}" y1="{y - h/2 + 24:.1f}" x2="{x + w/2:.1f}" y2="{y - h/2 + 24:.1f}" stroke="#cbd5e1" stroke-width="0.9"/>')
                sub_lines = s["sub"].split("\n")
                for li, sl in enumerate(sub_lines):
                    svg.append(f'<text x="{x}" y="{y - h/2 + 38 + li*13:.1f}" text-anchor="middle" font-family="{FONT}" font-size="9.3" fill="#475569">{esc(sl)}</text>')
            else:
                svg.append(f'<text x="{x}" y="{y + 4:.1f}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="700" fill="#111827">{esc(s["name"])}</text>')

    svg.append("</svg>")
    return "\n".join(svg), W, H


# ============================================================
# 4. 时序图渲染引擎（支持 alt / opt / loop 组合片段）
# ============================================================
def render_sequence_diagram(spec):
    """
    spec:
      lifelines: [(id, label, x), ...]
      fragments: [dict(kind='alt'|'opt'|'loop', label='', x0, x1, y0, y1, dividers=[y_div, ...], branch_labels=[(y, text), ...])]
      messages: [dict(src, dst, y, label, kind='sync'|'ret'|'self')]
      width, height
    """
    W = spec["width"]
    H = spec["height"]
    lifelines = spec["lifelines"]
    lmap = {lid: x for lid, _, x in lifelines}
    fragments = spec.get("fragments", [])
    messages = spec["messages"]

    svg = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
        svg_defs(),
        f'<rect x="0" y="0" width="{W}" height="{H}" fill="#ffffff"/>',
    ]

    top_y = 14
    box_h = 36
    line_top = top_y + box_h
    line_bot = H - 18

    # 生命线竖虚线
    for lid, label, lx in lifelines:
        bw = max(96, max(est_width(p, 11) for p in label.split("\n")) + 20)
        svg.append(f'<line x1="{lx}" y1="{line_top}" x2="{lx}" y2="{line_bot}" stroke="#64748b" stroke-width="1.1" stroke-dasharray="5,4"/>')
        svg.append(f'<rect x="{lx - bw/2:.1f}" y="{top_y}" width="{bw:.1f}" height="{box_h}" fill="#f8fafc" stroke="#1f2937" stroke-width="1.25" filter="url(#sh)"/>')
        parts = label.split("\n")
        if len(parts) == 1:
            svg.append(f'<text x="{lx}" y="{top_y + 22}" text-anchor="middle" font-family="{FONT}" font-size="11" font-weight="700" fill="#111827">{esc(parts[0])}</text>')
        else:
            svg.append(f'<text x="{lx}" y="{top_y + 15}" text-anchor="middle" font-family="{FONT}" font-size="10.5" font-weight="700" fill="#111827">{esc(parts[0])}</text>')
            svg.append(f'<text x="{lx}" y="{top_y + 29}" text-anchor="middle" font-family="{FONT}" font-size="9.3" fill="#475569">{esc(parts[1])}</text>')

    # 组合片段底层边框与虚线（位于激活条下方）
    for f in fragments:
        x0, x1, y0, y1 = f["x0"], f["x1"], f["y0"], f["y1"]
        svg.append(f'<rect x="{x0}" y="{y0}" width="{x1 - x0}" height="{y1 - y0}" fill="#f8fafc" fill-opacity="0.38" stroke="#334155" stroke-width="1.15"/>')
        for dy in f.get("dividers", []):
            svg.append(f'<line x1="{x0}" y1="{dy}" x2="{x1}" y2="{dy}" stroke="#475569" stroke-width="1" stroke-dasharray="4,3"/>')

    # 自动绘制轻量激活条
    for lid, _, lx in lifelines:
        ys = [m["y"] for m in messages if m["src"] == lid or m["dst"] == lid]
        if ys:
            ay0 = min(ys) - 6
            ay1 = max(ys) + 8
            svg.append(f'<rect x="{lx - 4.5:.1f}" y="{ay0:.1f}" width="9" height="{ay1 - ay0:.1f}" fill="#ffffff" stroke="#334155" stroke-width="1"/>')

    # 组合片段顶层五边形标签与条件文字（盖在激活条上方并配白底，永不遮字）
    for f in fragments:
        x0, x1, y0, y1 = f["x0"], f["x1"], f["y0"], f["y1"]
        kw = f["kind"]
        tw = max(44, len(kw) * 9 + 20)
        poly = f"{x0},{y0} {x0+tw},{y0} {x0+tw},{y0+13} {x0+tw-8},{y0+20} {x0},{y0+20}"
        svg.append(f'<polygon points="{poly}" fill="#e2e8f0" stroke="#334155" stroke-width="1.1"/>')
        svg.append(f'<text x="{x0 + 8}" y="{y0 + 14}" font-family="Consolas, {FONT}" font-size="10" font-weight="700" fill="#0f172a">{esc(kw)}</text>')
        if f.get("label"):
            lw = est_width(f["label"], 9.5) + 8
            svg.append(f'<rect x="{x0 + tw + 4:.1f}" y="{y0 + 3:.1f}" width="{lw:.1f}" height="14" rx="2" fill="#ffffff" fill-opacity="0.92"/>')
            svg.append(f'<text x="{x0 + tw + 8}" y="{y0 + 14}" font-family="{FONT}" font-size="9.5" font-weight="600" fill="#334155">{esc(f["label"])}</text>')
        for by, btxt in f.get("branch_labels", []):
            bw = est_width(btxt, 9.3) + 8
            svg.append(f'<rect x="{x0 + 5:.1f}" y="{by - 10.5:.1f}" width="{bw:.1f}" height="13.5" rx="2" fill="#ffffff" fill-opacity="0.92"/>')
            svg.append(f'<text x="{x0 + 8}" y="{by}" font-family="{FONT}" font-size="9.3" font-weight="600" fill="#475569">{esc(btxt)}</text>')

    # 消息箭头
    for m in messages:
        x1 = lmap[m["src"]]
        x2 = lmap[m["dst"]]
        y = m["y"]
        kind = m.get("kind", "sync")
        if kind == "self" or x1 == x2:
            svg.append(
                f'<path d="M {x1+5} {y} L {x1+34} {y} L {x1+34} {y+16} L {x1+5} {y+16}" '
                f'fill="none" stroke="#1f2937" stroke-width="1.15" marker-end="url(#arr)"/>'
            )
            sw = est_width(m["label"], 9.8) + 8
            svg.append(f'<rect x="{x1 + 37:.1f}" y="{y + 0.5:.1f}" width="{sw:.1f}" height="14" rx="2" fill="#ffffff" fill-opacity="0.92"/>')
            svg.append(f'<text x="{x1 + 40}" y="{y + 11}" font-family="{FONT}" font-size="9.8" fill="#111827">{esc(m["label"])}</text>')
        else:
            sx = x1 + (5 if x2 > x1 else -5)
            ex = x2 + (-5 if x2 > x1 else 5)
            dash = ' stroke-dasharray="4,3"' if kind == "ret" else ""
            mk = "url(#open-arr)" if kind == "ret" else "url(#arr)"
            svg.append(f'<line x1="{sx}" y1="{y}" x2="{ex}" y2="{y}" stroke="#1f2937" stroke-width="1.15"{dash} marker-end="{mk}"/>')
            mx = (sx + ex) / 2.0
            bw = est_width(m["label"], 9.8) + 10
            svg.append(f'<rect x="{mx - bw/2:.1f}" y="{y - 14.5:.1f}" width="{bw:.1f}" height="13" fill="#ffffff" fill-opacity="0.90"/>')
            svg.append(f'<text x="{mx:.1f}" y="{y - 5:.1f}" text-anchor="middle" font-family="{FONT}" font-size="9.8" fill="#111827">{esc(m["label"])}</text>')

    svg.append("</svg>")
    return "\n".join(svg), W, H
