"""Generate clean, grid-aligned, zero-crossing ER diagrams (SVG + >=2400px PNG) via headless Chrome.

Inspired by publication-grade academic ER diagrams:
- er_overview.png: Full 24-table conceptual/logical ER overview (clean monochrome academic style,
  grouped into 5 domain zones, orthogonal gutter routing, user-ownership bus to eliminate spaghetti).
- er_part1_core.png: Detailed 14-table core business ER diagram (Users, Inventory/PreEntry, Recipe/Shopping/AI).
- er_part2_analysis_infra.png: Detailed 10-table analysis, community & infrastructure ER diagram.
"""
from pathlib import Path
import shutil
import subprocess

BASE = Path(__file__).resolve().parents[1]
SRC_DIR = BASE / "figures" / "er_src"
OUT_DIR = BASE / "figures"

# ---------------------------------------------------------------------------
# SVG helper primitives
# ---------------------------------------------------------------------------

def esc(s: str) -> str:
    return (
        s.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace('"', "&quot;")
    )


def render_entity_box(
    x: int,
    y: int,
    w: int,
    title_cn: str,
    table_en: str,
    attrs: list[tuple[str, str]],  # (label, tag: 'PK' | 'FK' | '')
    header_bg: str = "#E2E8F0",
    header_fg: str = "#0F172A",
    border: str = "#334155",
    row_h: int = 21,
    header_h: int = 40,
) -> tuple[str, int]:
    """Return (svg_group, total_height)."""
    body_h = max(len(attrs) * row_h + 12, 24)
    total_h = header_h + body_h
    parts = [
        f'<g class="entity" id="tbl_{esc(table_en)}">',
        f'  <rect x="{x}" y="{y}" width="{w}" height="{total_h}" rx="4" ry="4" fill="#FFFFFF" stroke="{border}" stroke-width="1.4"/>',
        f'  <path d="M {x+4} {y} H {x+w-4} Q {x+w} {y} {x+w} {y+4} V {y+header_h} H {x} V {y+4} Q {x} {y} {x+4} {y} Z" fill="{header_bg}" stroke="{border}" stroke-width="1.4"/>',
        f'  <text x="{x + w/2}" y="{y + 17}" text-anchor="middle" font-size="13" font-weight="700" fill="{header_fg}">{esc(title_cn)}</text>',
        f'  <text x="{x + w/2}" y="{y + 33}" text-anchor="middle" font-size="11.5" font-family="Consolas,monospace" fill="{header_fg}" opacity="0.88">{esc(table_en)}</text>',
    ]
    cy = y + header_h + 18
    for label, tag in attrs:
        if tag == "PK":
            parts.append(
                f'  <text x="{x + 10}" y="{cy}" font-size="11.5" font-weight="700" text-decoration="underline" fill="#0F172A">{esc(label)}</text>'
            )
            parts.append(
                f'  <rect x="{x + w - 34}" y="{cy - 11}" width="26" height="14" rx="2" fill="#1E3A8A"/>'
                f'  <text x="{x + w - 21}" y="{cy - 1}" text-anchor="middle" font-size="9.5" font-weight="700" fill="#FFFFFF">PK</text>'
            )
        elif tag == "FK":
            parts.append(
                f'  <text x="{x + 10}" y="{cy}" font-size="11.5" fill="#1E293B">{esc(label)}</text>'
            )
            parts.append(
                f'  <rect x="{x + w - 34}" y="{cy - 11}" width="26" height="14" rx="2" fill="#E2E8F0" stroke="#94A3B8" stroke-width="0.8"/>'
                f'  <text x="{x + w - 21}" y="{cy - 1}" text-anchor="middle" font-size="9.5" font-weight="600" fill="#334155">FK</text>'
            )
        else:
            parts.append(
                f'  <text x="{x + 10}" y="{cy}" font-size="11.5" fill="#475569">{esc(label)}</text>'
            )
        cy += row_h
    parts.append("</g>")
    return "\n".join(parts), total_h


def render_zone(x: int, y: int, w: int, h: int, label: str, fill: str = "#F8FAFC", stroke: str = "#CBD5E1") -> str:
    return (
        f'<g class="zone">'
        f'  <rect x="{x}" y="{y}" width="{w}" height="{h}" rx="8" ry="8" fill="{fill}" stroke="{stroke}" stroke-width="1.2" stroke-dasharray="6,4"/>'
        f'  <rect x="{x+12}" y="{y-11}" width="{len(label)*13 + 20}" height="22" rx="4" fill="#FFFFFF" stroke="{stroke}" stroke-width="1"/>'
        f'  <text x="{x+22}" y="{y+4}" font-size="12" font-weight="700" fill="#1E3A8A">{esc(label)}</text>'
        f'</g>'
    )


def render_edge(
    pts: list[tuple[float, float]],
    m1: str = "",
    m2: str = "",
    m1_off: tuple[float, float] = (8, -6),
    m2_off: tuple[float, float] = (-26, -6),
    color: str = "#334155",
    dashed: bool = False,
    width: float = 1.4,
) -> str:
    d = f"M {pts[0][0]} {pts[0][1]} " + " ".join(f"L {px} {py}" for px, py in pts[1:])
    dash_attr = ' stroke-dasharray="5,4"' if dashed else ""
    parts = [f'<path d="{d}" fill="none" stroke="{color}" stroke-width="{width}"{dash_attr} stroke-linejoin="round"/>']
    if m1:
        parts.append(
            f'<text x="{pts[0][0] + m1_off[0]}" y="{pts[0][1] + m1_off[1]}" font-size="11" font-weight="700" font-family="Consolas,monospace" fill="#0F172A">{esc(m1)}</text>'
        )
    if m2:
        parts.append(
            f'<text x="{pts[-1][0] + m2_off[0]}" y="{pts[-1][1] + m2_off[1]}" font-size="11" font-weight="700" font-family="Consolas,monospace" fill="#0F172A">{esc(m2)}</text>'
        )
    return "\n".join(parts)


def wrap_svg(w: int, h: int, title: str, subtitle: str, body: str) -> str:
    return f"""<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8">
<style>
  *{{box-sizing:border-box;margin:0;padding:0}}
  body{{background:#FFFFFF;width:{w}px;height:{h}px;overflow:hidden;font-family:"Microsoft YaHei","PingFang SC",sans-serif}}
</style></head>
<body>
<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">
  <rect x="0" y="0" width="{w}" height="{h}" fill="#FFFFFF"/>
  <text x="36" y="42" font-size="22" font-weight="700" fill="#0F172A">{esc(title)}</text>
  <text x="36" y="64" font-size="12.5" fill="#475569">{esc(subtitle)}</text>
  <line x1="36" y1="78" x2="{w - 36}" y2="78" stroke="#CBD5E1" stroke-width="1.2"/>
  {body}
</svg>
</body></html>"""


# ---------------------------------------------------------------------------
# Diagram 1: Overall 24-table ER Diagram (er_overview)
# ---------------------------------------------------------------------------

def build_overview() -> tuple[str, int, int]:
    W, H = 1680, 1080
    elements = []

    # Five clean domain zones arranged in 2 rows:
    # Top row (y=108..590): Zone 1 (User & Perm), Zone 2 (Inventory & PreEntry), Zone 3 (Recipe & Shopping & AI)
    # Bottom row (y=630..1040): Zone 4 (Ledger, Report & Community), Zone 5 (Notify & Common Infra)
    elements.append(render_zone(36, 106, 360, 488, "一、用户与权限管理（4 张表）", "#F8FAFC", "#94A3B8"))
    elements.append(render_zone(436, 106, 560, 488, "二、冰箱库存与预录入隔离（4 张表）", "#F8FAFC", "#94A3B8"))
    elements.append(render_zone(1036, 106, 608, 488, "三、菜谱规划、采购清单与 AI 配菜（6 张表）", "#F8FAFC", "#94A3B8"))
    elements.append(render_zone(36, 636, 960, 404, "四、双轨账单、月报分析与社区治理（5 张表）", "#F8FAFC", "#94A3B8"))
    elements.append(render_zone(1036, 636, 608, 404, "五、横切通知与运维基础设施（5 张表）", "#F8FAFC", "#94A3B8"))

    # Helper to place entity and record bbox
    boxes: dict[str, tuple[int, int, int, int]] = {}

    def add_box(key, x, y, w, cn, attrs, hdr_bg="#E2E8F0", hdr_fg="#0F172A"):
        svg, h = render_entity_box(x, y, w, cn, key, attrs, header_bg=hdr_bg, header_fg=hdr_fg, row_h=20, header_h=38)
        elements.append(svg)
        boxes[key] = (x, y, w, h)

    # --- Zone 1 (x=54..378) ---
    add_box("user_account", 56, 134, 320, "用户账号（三角色单表继承）", [
        ("user_id", "PK"), ("username / open_id", ""), ("role / account_status", ""), ("session_version", ""),
    ], "#1E3A8A", "#FFFFFF")
    add_box("user_profile", 56, 286, 320, "用户偏好与居家人数", [
        ("id", "PK"), ("user_id", "FK"), ("household_size / reminder_time", ""),
    ])
    add_box("system_config", 56, 406, 152, "系统参数", [
        ("id", "PK"), ("config_key", ""), ("config_value", ""),
    ])
    add_box("food_dict_item", 222, 406, 154, "食材日用品字典", [
        ("dict_id", "PK"), ("std_name / item_type", ""), ("default_zone", ""),
    ])

    # --- Zone 2 (x=456..976) ---
    add_box("pre_entry_batch", 456, 134, 240, "预录入批次", [
        ("id", "PK"), ("user_id", "FK"), ("source / total_warning", ""), ("confirmed_at", ""),
    ], "#1E3A8A", "#FFFFFF")
    add_box("pre_entry_item", 732, 134, 244, "预录入候选条目", [
        ("pre_id", "PK"), ("batch_id / user_id", "FK"), ("dict_id / shopping_item_id", "FK"), ("item_type / process_status", ""),
    ])
    add_box("food_item", 456, 354, 244, "冰箱食材库存", [
        ("food_id", "PK"), ("user_id / dict_id", "FK"), ("pre_entry_item_id", "FK"), ("storage_zone / status", ""), ("first_warned_at", ""),
    ], "#1E3A8A", "#FFFFFF")
    add_box("consumption_log", 732, 354, 244, "消耗与丢弃流水", [
        ("log_id", "PK"), ("food_id / user_id / dict_id", "FK"), ("action_type / portion_ratio", ""), ("waste_amount / operation_id", ""),
    ])

    # --- Zone 3 (x=1056..1624) ---
    add_box("recipe", 1056, 134, 252, "公开菜谱", [
        ("recipe_id", "PK"), ("author_id", "FK"), ("servings / audit_status / version", ""),
    ], "#1E3A8A", "#FFFFFF")
    add_box("recipe_ingredient", 1356, 134, 268, "菜谱配料明细", [
        ("id", "PK"), ("recipe_id / dict_id", "FK"), ("quantity(可空=适量) / main_ingredient", ""),
    ])
    add_box("freshness_tip", 1056, 268, 252, "保鲜常识（U17）", [
        ("id", "PK"), ("dict_id", "FK"), ("title / published", ""),
    ])
    add_box("ai_recipe_record", 1356, 268, 268, "AI 配菜留存历史", [
        ("record_id", "PK"), ("user_id", "FK"), ("request_id / feedback", ""),
    ])
    add_box("shopping_item", 1056, 408, 252, "采购清单条目", [
        ("item_id", "PK"), ("user_id / dict_id", "FK"), ("ai_record_id / pre_entry_batch_id", "FK"), ("buy_status / sync_revision", ""),
    ], "#1E3A8A", "#FFFFFF")
    add_box("shopping_item_recipe", 1356, 408, 268, "清单-菜谱贡献关联", [
        ("id", "PK"), ("shopping_item_id / recipe_id", "FK"), ("contribution_quantity", ""),
    ])

    # --- Zone 4 (x=56..976) ---
    add_box("expense_record", 56, 668, 276, "双轨消费账单", [
        ("expense_id", "PK"), ("user_id / food_id / pre_entry_item_id", "FK"), ("expense_type / amount / purchase_date", ""), ("source_key", ""),
    ], "#1E3A8A", "#FFFFFF")
    add_box("monthly_report", 374, 668, 276, "月度消费损耗报告", [
        ("report_id", "PK"), ("user_id", "FK"), ("report_month / total_cost / waste_cost", ""), ("util_rate / timely_rate / score", ""),
    ])
    add_box("reduce_advice", 692, 668, 284, "次月 0.8 减量建议", [
        ("id", "PK"), ("user_id", "FK"), ("applicable_month / category", ""), ("factor / status", ""),
    ])
    add_box("recipe_favorite", 56, 858, 430, "统一菜谱与 AI 菜品收藏夹（U14）", [
        ("id", "PK"), ("user_id / recipe_id / ai_record_id", "FK"), ("target_type / dish_key / dish_snapshot", ""),
    ])
    add_box("report_ticket", 536, 858, 440, "社区违规菜谱举报工单（UC-12）", [
        ("ticket_id", "PK"), ("user_id / recipe_id / handler_id", "FK"), ("ticket_status / handle_note / version", ""),
    ])

    # --- Zone 5 (x=1056..1624) ---
    add_box("notification", 1056, 668, 264, "站内通知", [
        ("id", "PK"), ("user_id", "FK"), ("business_key / read_at", ""),
    ])
    add_box("msg_subscription", 1360, 668, 264, "订阅消息授权台账", [
        ("id", "PK"), ("user_id", "FK"), ("template_id / remaining_count", ""),
    ])
    add_box("push_log", 1056, 804, 264, "每日推送日志", [
        ("id", "PK"), ("user_id", "FK"), ("business_date / result", ""),
    ])
    add_box("audit_log", 1360, 804, 264, "不可篡改审计日志（U11）", [
        ("id", "PK"), ("operator_id", "FK"), ("trace_id / action / result", ""),
    ])
    add_box("job_run_log", 1056, 932, 568, "定时任务 J1–J4 运行与重启补偿日志（U1）", [
        ("id", "PK"), ("job_key / business_date / status / cursor / attempt", ""),
    ])

    # --- Clean orthogonal edges inside & between zones (zero box crossing!) ---
    # 1. user_account -> user_profile (vertical straight, labels on opposite sides)
    elements.append(render_edge([(216, 264), (216, 286)], "1", "0..1", (-16, 13), (6, -5)))

    # 2. pre_entry_batch -> pre_entry_item (horizontal straight, 1 above, 1..* below)
    elements.append(render_edge([(696, 194), (732, 194)], "1", "1..*", (4, -6), (-28, 14)))

    # 3. pre_entry_item -> food_item (gutter at y=308)
    elements.append(render_edge([(854, 264), (854, 308), (578, 308), (578, 354)], "0..1", "0..1", (6, 14), (6, -8)))

    # 4. food_item -> consumption_log (horizontal straight, 1 above, 0..* below)
    elements.append(render_edge([(700, 424), (732, 424)], "1", "0..*", (4, -6), (-26, 14)))

    # 5. recipe -> recipe_ingredient (horizontal straight)
    elements.append(render_edge([(1308, 186), (1356, 186)], "1", "1..*", (4, -6), (-28, 14)))

    # 6. shopping_item -> shopping_item_recipe (horizontal straight)
    elements.append(render_edge([(1308, 472), (1356, 472)], "1", "0..*", (4, -6), (-28, 14)))

    # 7. recipe -> shopping_item_recipe (via clean vertical channel x=1336)
    elements.append(render_edge([(1308, 224), (1336, 224), (1336, 444), (1356, 444)], "1", "0..*", (4, -6), (-28, -6)))

    # 8. ai_recipe_record -> shopping_item (clean elbow x=1320)
    elements.append(render_edge([(1356, 336), (1320, 336), (1320, 434), (1308, 434)], "0..1", "0..*", (-30, -6), (-28, 14)))

    # 9. food_item -> expense_record (enters right side of expense_record top, clear of zone badge)
    elements.append(render_edge([(578, 504), (578, 612), (316, 612), (316, 668)], "0..1", "0..1", (6, 14), (6, -8)))

    # 10. pre_entry_item -> expense_record (enters right of expense_record via channel x=416, y=622, x=352 -> right edge)
    elements.append(render_edge([(732, 240), (714, 240), (714, 326), (416, 326), (416, 622), (352, 622), (352, 718), (332, 718)], "0..1", "0..1", (-28, -6), (4, -6)))

    # 11. pre_entry_batch <-> shopping_item (U6: via channel y=604, x=1016)
    elements.append(render_edge([(456, 224), (426, 224), (426, 566), (1016, 566), (1016, 472), (1056, 472)], "0..1", "0..*", (-28, -6), (-26, -6), dashed=True))

    # 12. Ownership & dictionary summary note banner (replaces 18 spaghetti user_id/dict_id wires!)
    elements.append(
        '<g id="bus_legend">'
        '  <rect x="36" y="1048" width="1608" height="24" rx="4" fill="#EFF6FF" stroke="#BFDBFE" stroke-width="1"/>'
        '  <text x="50" y="1064" font-size="11.5" fill="#1E3A8A">'
        '    说明：（1）为保持拓扑清晰，各业务表经 user_id 与 user_account 的 1:0..* 强隔离归属、以及经 dict_id 与 food_dict_item 的 0..1:0..* 词典关联已通过卡片内 FK 徽章显式标注，详图见图 6-2 与图 6-3；'
        '    （2）虚线表示跨子系统事件/批次松耦合关联（U6 采购转入）。'
        '  </text>'
        '</g>'
    )

    svg = wrap_svg(
        W, H,
        "鲜厨管家全库 24 张表总体 E-R 图",
        "按五大业务域网格排布，仅展示实体名、主键（PK）、逻辑外键（FK）与核心关系多重性；物理字段类型与索引见 6.3 节",
        "\n".join(elements),
    )
    return svg, W, H


# ---------------------------------------------------------------------------
# Diagram 2: Core Business Detailed ER (14 tables, er_part1_core)
# ---------------------------------------------------------------------------

def build_part1() -> tuple[str, int, int]:
    W, H = 1630, 1180
    elements = []

    elements.append(render_zone(36, 104, 480, 1040, "子系统一：用户与权限管理（4 张表）", "#F8FAFC", "#94A3B8"))
    elements.append(render_zone(556, 104, 480, 1040, "子系统二：冰箱库存与预录入（4 张表）", "#F8FAFC", "#94A3B8"))
    elements.append(render_zone(1076, 104, 518, 1040, "子系统三：菜谱、采购清单与 AI（6 张表）", "#F8FAFC", "#94A3B8"))

    def add(x, y, w, cn, key, attrs, dark=False):
        svg, h = render_entity_box(
            x, y, w, cn, key, attrs,
            header_bg="#1E3A8A" if dark else "#E2E8F0",
            header_fg="#FFFFFF" if dark else "#0F172A",
            row_h=19, header_h=36,
        )
        elements.append(svg)
        return x, y, w, h

    # Col 1: User & Perm (4 tables, stacked cleanly with generous vertical spacing)
    add(56, 130, 440, "用户账号（三角色单表继承）", "user_account", [
        ("user_id", "PK"), ("username / password_hash / open_id", ""), ("role (USER / CONTENT_ADMIN / SYSTEM_ADMIN)", ""),
        ("account_status (NORMAL / LOCKED / BANNED)", ""), ("failed_count / lock_until / session_version", ""),
    ], dark=True)

    add(56, 306, 440, "普通用户偏好与居家人数", "user_profile", [
        ("id", "PK"), ("user_id (唯一，仅 USER 建行)", "FK"), ("nickname / household_size (1~10)", ""),
        ("allergies (JSON) / reminder_time (09:00)", ""),
    ])

    add(56, 464, 440, "全局可热配系统参数（U10）", "system_config", [
        ("id", "PK"), ("config_key (唯一，10 个固定键)", ""), ("config_value / value_type / description", ""),
    ])

    add(56, 608, 440, "标准食材与日用品字典", "food_dict_item", [
        ("dict_id", "PK"), ("std_name (唯一) / item_type / category (11 品类)", ""),
        ("default_zone (U27) / base_unit", ""), ("fridge_default_days / freezer_default_days", ""),
        ("ambient_default_days (可空 U3) / daily_rate_per_person", ""), ("deleted", ""),
    ])

    # Col 2: Inventory & PreEntry (4 tables)
    add(576, 130, 440, "预录入隔离批次（U5 / U6）", "pre_entry_batch", [
        ("id", "PK"), ("user_id", "FK"), ("source / source_ref / total_amount", ""),
        ("filtered_count / total_warning / total_reviewed", ""), ("receipt_object_key / confirmed_at / content_revision", ""),
    ], dark=True)

    add(576, 316, 440, "预录入候选条目（U18）", "pre_entry_item", [
        ("pre_id", "PK"), ("batch_id / user_id", "FK"), ("dict_id / shopping_item_id", "FK"),
        ("raw_name / item_type / category / quantity / unit / price", ""),
        ("storage_zone / expire_date / confidence / process_status", ""),
    ])

    add(576, 512, 440, "冰箱全分区食材库存（U19 / U28）", "food_item", [
        ("food_id", "PK"), ("user_id / dict_id / pre_entry_item_id (唯一)", "FK"),
        ("family_space_id (预留恒空 U19)", ""), ("name / category / storage_zone / unit", ""),
        ("quantity / initial_quantity / price / purchase_date", ""),
        ("expire_date / status / overdue_days", ""), ("first_warned_at / first_warned_ratio / deleted", ""),
    ], dark=True)

    add(576, 742, 440, "食材消耗与丢弃流转流水", "consumption_log", [
        ("log_id", "PK"), ("food_id / user_id / dict_id (冗余)", "FK"),
        ("category (冗余) / action_type / quantity / portion_ratio", ""),
        ("waste_amount / used_days / household_size", ""),
        ("operation_id / request_digest (幂等)", ""), ("price_snapshot / warned_snapshot / expire_date_snapshot", ""),
    ])

    # Col 3: Recipe, Shopping & AI (6 tables)
    add(1096, 130, 448, "公开菜谱与社区投稿（UC-12）", "recipe", [
        ("recipe_id", "PK"), ("author_id", "FK"), ("title / tags (U25) / cook_time_minutes / servings (U26)", ""),
        ("steps / image_keys / source / audit_status / is_featured", ""), ("reject_reason / version (乐观锁) / deleted", ""),
    ], dark=True)

    add(1096, 304, 448, "菜谱配料明细（U26）", "recipe_ingredient", [
        ("id", "PK"), ("recipe_id / dict_id", "FK"), ("name / quantity (可空=适量) / unit / main_ingredient", ""),
    ])

    add(1096, 434, 448, "保鲜常识（内容管理员维护 U17）", "freshness_tip", [
        ("id", "PK"), ("dict_id (可空)", "FK"), ("title / content / published / deleted", ""),
    ])

    add(1096, 566, 448, "采购清单条目（U20 / U24）", "shopping_item", [
        ("item_id", "PK"), ("user_id / dict_id", "FK"), ("ai_record_id / pre_entry_batch_id", "FK"),
        ("ingredient_name / quantity / unit / buy_status / source", ""), ("sync_revision (离线同步) / deleted", ""),
    ], dark=True)

    add(1096, 740, 448, "采购清单-菜谱多对多贡献（U20）", "shopping_item_recipe", [
        ("id", "PK"), ("user_id / shopping_item_id / recipe_id", "FK"), ("contribution_quantity (删菜回减)", ""),
    ])

    add(1096, 874, 448, "AI 智能配菜留存历史（Iter 2）", "ai_recipe_record", [
        ("record_id", "PK"), ("user_id", "FK"), ("request_id (唯一幂等) / household_size / feedback", ""),
        ("urgent_snapshot (JSON) / recipes_content (JSON) / deleted", ""),
    ])

    # Clean orthogonal edges strictly inside gutters!
    # user_account -> user_profile
    elements.append(render_edge([(276, 274), (276, 306)], "1", "0..1", (6, 12), (6, -4)))
    # user_account -> pre_entry_batch (across gutter x=536)
    elements.append(render_edge([(496, 194), (576, 194)], "1", "0..*", (6, -6), (-28, -6)))
    # user_account -> food_item (via gutter x=532)
    elements.append(render_edge([(496, 224), (532, 224), (532, 574), (576, 574)], "1", "0..*", (6, -6), (-28, -6)))
    # pre_entry_batch -> pre_entry_item
    elements.append(render_edge([(796, 274), (796, 316)], "1", "1..*", (6, 12), (6, -6)))
    # pre_entry_item -> food_item
    elements.append(render_edge([(796, 460), (796, 512)], "0..1", "0..1", (6, 14), (6, -6)))
    # food_item -> consumption_log
    elements.append(render_edge([(796, 694), (796, 742)], "1", "0..*", (6, 12), (6, -6)))
    # food_dict_item -> food_item (across gutter)
    elements.append(render_edge([(496, 650), (576, 650)], "0..1", "0..*", (6, -6), (-28, -6)))
    # recipe -> recipe_ingredient
    elements.append(render_edge([(1320, 274), (1320, 304)], "1", "1..*", (6, 12), (6, -4)))
    # shopping_item -> shopping_item_recipe
    elements.append(render_edge([(1320, 710), (1320, 740)], "1", "0..*", (6, 12), (6, -4)))
    # recipe -> shopping_item_recipe (via right margin x=1572, labels cleanly outside right edge)
    elements.append(render_edge([(1544, 210), (1576, 210), (1576, 790), (1544, 790)], "1", "0..*", (6, -6), (6, -6)))
    # ai_recipe_record -> shopping_item (via left gutter x=1058)
    elements.append(render_edge([(1096, 930), (1058, 930), (1058, 664), (1096, 664)], "0..1", "0..*", (-34, -6), (-28, -6)))
    # pre_entry_batch -> shopping_item (dashed U6 via gutter x=1048)
    elements.append(render_edge([(1016, 214), (1048, 214), (1048, 624), (1096, 624)], "0..1", "0..*", (4, -6), (-28, -6), dashed=True))

    svg = wrap_svg(
        W, H,
        "核心业务分域 E-R 图（子系统一至三 · 14 张表）",
        "展开用户与权限、冰箱库存与预录入隔离、菜谱规划与采购清单及 AI 配菜全部业务属性与关键逻辑关联",
        "\n".join(elements),
    )
    return svg, W, H


# ---------------------------------------------------------------------------
# Diagram 3: Analysis, Community & Infra Detailed ER (10 tables + refs, er_part2)
# ---------------------------------------------------------------------------

def build_part2() -> tuple[str, int, int]:
    W, H = 1600, 1020
    elements = []

    elements.append(render_zone(36, 104, 340, 880, "上游核心实体引用（5 张）", "#F1F5F9", "#94A3B8"))
    elements.append(render_zone(416, 104, 560, 880, "子系统四：消费损耗分析与社区（5 张表）", "#F8FAFC", "#94A3B8"))
    elements.append(render_zone(1016, 104, 548, 880, "子系统五：横切通知与基础设施（5 张表）", "#F8FAFC", "#94A3B8"))

    def add(x, y, w, cn, key, attrs, dark=False, ref=False):
        bg = "#1E3A8A" if dark else ("#CBD5E1" if ref else "#E2E8F0")
        fg = "#FFFFFF" if dark else "#0F172A"
        svg, h = render_entity_box(x, y, w, cn, key, attrs, header_bg=bg, header_fg=fg, row_h=19, header_h=36)
        elements.append(svg)
        return x, y, w, h

    # Col 1: Core refs (5 compact reference cards)
    add(56, 134, 300, "用户账号（引用）", "user_account", [("user_id", "PK"), ("role / account_status", "")], ref=True)
    add(56, 266, 300, "冰箱食材（引用）", "food_item", [("food_id", "PK"), ("user_id / status", "")], ref=True)
    add(56, 398, 300, "预录入条目（引用）", "pre_entry_item", [("pre_id", "PK"), ("user_id / process_status", "")], ref=True)
    add(56, 568, 300, "公开菜谱（引用）", "recipe", [("recipe_id", "PK"), ("author_id / audit_status", "")], ref=True)
    add(56, 718, 300, "AI 配菜记录（引用）", "ai_recipe_record", [("record_id", "PK"), ("user_id / feedback", "")], ref=True)

    # Col 2: Subsystem 4 (5 tables)
    add(436, 134, 520, "双轨消费账单（U23）", "expense_record", [
        ("expense_id", "PK"), ("user_id / food_id (唯一) / pre_entry_item_id (唯一)", "FK"),
        ("source_key (幂等) / expense_type (FOOD / NON_FOOD)", ""), ("category / amount / purchase_date / deleted", ""),
    ], dark=True)

    add(436, 304, 520, "月度消费损耗归档报告（J3）", "monthly_report", [
        ("report_id", "PK"), ("user_id", "FK"), ("report_month (YYYY-MM) / total_cost / food_cost / non_food_cost", ""),
        ("waste_cost / cost_waste_rate / util_rate / timely_rate / score", ""), ("category_metrics (JSON) / archived_at", ""),
    ])

    add(436, 488, 520, "次月 0.8 减量采购建议（U7 / U22）", "reduce_advice", [
        ("id", "PK"), ("user_id", "FK"), ("applicable_month / category / factor (0.80) / status", ""),
    ])

    add(436, 616, 520, "统一菜谱与 AI 菜品收藏夹（U14）", "recipe_favorite", [
        ("id", "PK"), ("user_id / recipe_id / ai_record_id", "FK"),
        ("target_type (RECIPE / AI_DISH) / dish_key", ""), ("dish_snapshot (独立快照 JSON) / deleted", ""),
    ])

    add(436, 784, 520, "社区违规菜谱举报工单（UC-12）", "report_ticket", [
        ("ticket_id", "PK"), ("user_id (举报人) / recipe_id / handler_id", "FK"),
        ("reason / ticket_status / handle_note / handled_at", ""), ("version (乐观锁)", ""),
    ], dark=True)

    # Col 3: Subsystem 5 (5 tables)
    add(1036, 134, 508, "站内预警与审核结果通知", "notification", [
        ("id", "PK"), ("user_id", "FK"), ("business_key (唯一去重) / title / content / read_at / deleted", ""),
    ])

    add(1036, 266, 508, "微信订阅消息一次性授权台账（U2）", "msg_subscription", [
        ("id", "PK"), ("user_id", "FK"), ("template_id / open_id / remaining_count / reserved_count", ""),
    ])

    add(1036, 398, 508, "每日红色临期推送日志（U2）", "push_log", [
        ("id", "PK"), ("user_id", "FK"), ("business_date / request_key (唯一) / result (SUCCESS/FAILED/NO_QUOTA)", ""),
        ("attempts / provider_code / completed_at", ""),
    ])

    add(1036, 556, 508, "不可篡改安全审计日志（U11 仅追加）", "audit_log", [
        ("id", "PK"), ("operator_id (匿名登录失败可空)", "FK"), ("trace_id / action / target / result / occurred_at", ""),
        ("before_value (脱敏 JSON) / after_value (脱敏 JSON)", ""),
    ], dark=True)

    add(1036, 726, 508, "定时任务 J1–J4 运行与重启补偿日志（U1）", "job_run_log", [
        ("id", "PK"), ("job_key (J1~J4) / business_date (联合唯一)", ""),
        ("status (RUNNING/SUCCESS/FAILED) / cursor / attempt", ""), ("started_at / completed_at / summary", ""),
    ])

    # Clean gutter edges (zero crossings!)
    # food_item -> expense_record
    elements.append(render_edge([(356, 306), (392, 306), (392, 186), (436, 186)], "0..1", "0..1", (4, -6), (-30, -6)))
    # pre_entry_item -> expense_record
    elements.append(render_edge([(356, 438), (402, 438), (402, 224), (436, 224)], "0..1", "0..1", (4, -6), (-30, -6)))
    # recipe -> recipe_favorite
    elements.append(render_edge([(356, 610), (396, 610), (396, 668), (436, 668)], "0..1", "0..*", (4, -6), (-28, -6)))
    # recipe -> report_ticket
    elements.append(render_edge([(356, 636), (388, 636), (388, 840), (436, 840)], "1", "0..*", (4, -6), (-28, -6)))
    # ai_recipe_record -> recipe_favorite
    elements.append(render_edge([(356, 760), (404, 760), (404, 706), (436, 706)], "0..1", "0..*", (4, -6), (-28, -6)))
    # user_account -> top bus to notification / msg_subscription / push_log / audit_log
    elements.append(render_edge([(356, 160), (398, 160), (398, 118), (998, 118), (998, 184), (1036, 184)], "1", "0..*", (4, -6), (-28, -6), dashed=True))
    elements.append(render_edge([(998, 184), (998, 316), (1036, 316)], "", "0..*", (0, 0), (-28, -6), dashed=True))
    elements.append(render_edge([(998, 316), (998, 456), (1036, 456)], "", "0..*", (0, 0), (-28, -6), dashed=True))
    elements.append(render_edge([(998, 456), (998, 616), (1036, 616)], "", "0..*", (0, 0), (-28, -6), dashed=True))

    svg = wrap_svg(
        W, H,
        "消费分析、社区与基础设施分域 E-R 图（子系统四至五 · 10 张表）",
        "展开双轨账单、月报与减量建议、社区收藏与举报工单、通知推送及不可篡改审计与任务补偿日志",
        "\n".join(elements),
    )
    return svg, W, H


def find_browser() -> str:
    for c in (
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    ):
        if Path(c).is_file():
            return c
    for name in ("chrome", "msedge"):
        found = shutil.which(name)
        if found:
            return found
    raise SystemExit("Chrome or Edge not found.")


def main():
    SRC_DIR.mkdir(parents=True, exist_ok=True)
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    browser = find_browser()

    jobs = [
        ("er_overview", build_overview),
        ("er_part1_core", build_part1),
        ("er_part2_analysis_infra", build_part2),
    ]
    for name, fn in jobs:
        html, w, h = fn()
        html_path = SRC_DIR / f"{name}.html"
        png_path = OUT_DIR / f"{name}.png"
        html_path.write_text(html, encoding="utf-8")
        subprocess.run(
            [
                browser,
                "--headless=new",
                "--disable-gpu",
                "--hide-scrollbars",
                f"--window-size={w},{h}",
                "--force-device-scale-factor=2",
                f"--screenshot={png_path}",
                html_path.as_uri(),
            ],
            check=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
        )
        print(f"Rendered {png_path.name} ({w*2}x{h*2}, {png_path.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
