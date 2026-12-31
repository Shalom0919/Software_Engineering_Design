# -*- coding: utf-8 -*-
"""
自然错落聚簇 + 自适应紧凑类框 + 自由斜直线 标准 UML 2.5 分析类图
完全对标《旅途印记》Draw.io 清爽呼吸感（纯白无网格、零交叉、无箭头多余文字、不显示编程语言类型）：
- Iteration 1: 14 个核心分析类（User 抽象基类派生 RegisteredUser / ContentAdmin / SystemAdmin）
- Iteration 2: 演进新增 LLMService / AIRecipeRecord / ReportTicket，共 17 个类
所有核心业务闭环完整，内置框体碰撞与线段交叉自动校验（0 碰撞、0 交叉）。
"""
import math
import sys
from pathlib import Path
from playwright.sync_api import sync_playwright

sys.path.insert(0, str(Path(__file__).parent))
from uml_engines import render_class_diagram, est_width

BASE_DIR = Path(__file__).resolve().parent.parent
FIG_DIR = BASE_DIR / "figures"
SVG_DIR = BASE_DIR / "svg"
TMP_DIR = BASE_DIR / ".cache_html"
for _d in (FIG_DIR, SVG_DIR, TMP_DIR):
    _d.mkdir(parents=True, exist_ok=True)


def auto_box(c, line_h=13.5):
    hdr_w = est_width(c["name"], 11.5) + 26
    body_lines = c["attrs"] + c["methods"]
    body_w = max((est_width(s, 9.5) for s in body_lines), default=76) + 18
    w = int(max(106, hdr_w, body_w))
    hdr_h = 25
    attr_h = max(14, len(c["attrs"]) * line_h + 9) if c["attrs"] else 14
    meth_h = max(14, len(c["methods"]) * line_h + 9) if c["methods"] else 14
    h = hdr_h + attr_h + meth_h
    c["w"] = w
    return {
        "x": c["x"], "y": c["y"], "w": w, "h": h,
        "cx": c["x"] + w / 2, "cy": c["y"] + h / 2,
        "right": c["x"] + w, "bot": c["y"] + h,
    }


def port_pt(box, side, off=0.0):
    if side == "top":
        return box["cx"] + off, box["y"]
    if side == "bottom":
        return box["cx"] + off, box["bot"]
    if side == "left":
        return box["x"], box["cy"] + off
    return box["right"], box["cy"] + off


def mult_near(p_start, p_end, dist=16.0, perp=11.0):
    dx = p_end[0] - p_start[0]
    dy = p_end[1] - p_start[1]
    L = math.hypot(dx, dy) or 1.0
    ux, uy = dx / L, dy / L
    nx, ny = -uy, ux
    return (p_start[0] + ux * dist + nx * perp, p_start[1] + uy * dist + ny * perp)


def make_rel(b, src, dst, s_side, d_side, kind="assoc", s_off=0, d_off=0,
             m1=None, m2=None, m1_d=16, m1_p=11, m2_d=16, m2_p=11, pts=None):
    p0 = port_pt(b[src], s_side, s_off)
    p1 = port_pt(b[dst], d_side, d_off)
    r = {
        "src": src, "dst": dst,
        "s_side": s_side, "d_side": d_side,
        "s_off": s_off, "d_off": d_off,
        "kind": kind,
    }
    if pts:
        r["pts"] = pts
    first_target = pts[0] if pts else p1
    last_src = pts[-1] if pts else p0
    if m1:
        r["m1"] = m1
        r["m1_pos"] = mult_near(p0, first_target, m1_d, m1_p)
    if m2:
        r["m2"] = m2
        r["m2_pos"] = mult_near(p1, last_src, m2_d, m2_p)
    return r


def _ccw(A, B, C):
    return (C[1] - A[1]) * (B[0] - A[0]) > (B[1] - A[1]) * (C[0] - A[0])


def _seg_intersect(p1, p2, p3, p4):
    for a in (p1, p2):
        for b in (p3, p4):
            if math.hypot(a[0] - b[0], a[1] - b[1]) < 2.0:
                return False
    return (_ccw(p1, p3, p4) != _ccw(p2, p3, p4)) and (_ccw(p1, p2, p3) != _ccw(p1, p2, p4))


def _seg_hits_box(p1, p2, box, pad=2.0):
    x1, y1, x2, y2 = box["x"] - pad, box["y"] - pad, box["right"] + pad, box["bot"] + pad
    edges = [((x1, y1), (x2, y1)), ((x2, y1), (x2, y2)), ((x2, y2), (x1, y2)), ((x1, y2), (x1, y1))]
    for e1, e2 in edges:
        if _seg_intersect(p1, p2, e1, e2):
            return True
    return False


def check_geometry(name, b, rels):
    ids = list(b.keys())
    box_overlaps = []
    for i in range(len(ids)):
        for j in range(i + 1, len(ids)):
            a, c = b[ids[i]], b[ids[j]]
            if not (a["right"] + 8 < c["x"] or c["right"] + 8 < a["x"] or a["bot"] + 8 < c["y"] or c["bot"] + 8 < a["y"]):
                box_overlaps.append((ids[i], ids[j]))

    rel_segs = []
    for r in rels:
        p0 = port_pt(b[r["src"]], r["s_side"], r.get("s_off", 0))
        p1 = port_pt(b[r["dst"]], r["d_side"], r.get("d_off", 0))
        pts = [p0] + list(r.get("pts", [])) + [p1]
        segs = [(pts[k], pts[k + 1]) for k in range(len(pts) - 1)]
        rel_segs.append((r, segs))

    box_hits = []
    for r, segs in rel_segs:
        for cid, box in b.items():
            if cid in (r["src"], r["dst"]):
                continue
            for s1, s2 in segs:
                if _seg_hits_box(s1, s2, box):
                    box_hits.append((f"{r['src']}->{r['dst']}", cid))
                    break

    crossings = []
    for i in range(len(rel_segs)):
        r1, segs1 = rel_segs[i]
        for j in range(i + 1, len(rel_segs)):
            r2, segs2 = rel_segs[j]
            hit = False
            for a1, a2 in segs1:
                for b1, b2 in segs2:
                    if _seg_intersect(a1, a2, b1, b2):
                        crossings.append((f"{r1['src']}->{r1['dst']}", f"{r2['src']}->{r2['dst']}"))
                        hit = True
                        break
                if hit:
                    break

    print(f"[{name}] classes={len(b)}, rels={len(rels)} | box_overlaps={len(box_overlaps)}, edge_hits_box={len(box_hits)}, crossings={len(crossings)}")
    for x in box_overlaps:
        print("   BOX OVERLAP:", x)
    for x in box_hits:
        print("   EDGE HITS BOX:", x)
    for x in crossings:
        print("   CROSSING:", x)


def build_iter1():
    lh = 13.5
    # 14 个核心分析类（零框碰撞、零线段交叉、纯斜直线为主）：
    # 顶排：WechatAuthService | User(abstract) | SystemConfig
    # 二排：RegisteredUser | ContentAdmin | SystemAdmin
    # 三排：PreEntryItem | FoodItem | ShoppingItem | Recipe | FoodDictItem
    # 底排：ExpenseRecord | ConsumptionLog | MonthlyReport
    classes = [
        # 顶层
        {
            "id": "WechatAuthService", "name": "WechatAuthService",
            "x": 156, "y": 46,
            "attrs": ["-appId", "-templateId", "-timeoutSec"],
            "methods": ["+code2Session()", "+sendExpireMsg()"],
        },
        {
            "id": "User", "name": "User", "abstract": True,
            "x": 476, "y": 24,
            "attrs": ["-userId", "-username", "-passwordHash", "-openId", "-failedCount", "-lockUntil", "-accountStatus"],
            "methods": ["+login()", "+logout()", "+verifyLockStatus()"],
        },
        {
            "id": "SystemConfig", "name": "SystemConfig",
            "x": 920, "y": 24,
            "attrs": ["-maxLoginAttempts", "-lockDurationMinutes", "-fridgeNearDays", "-fridgeUrgentDays", "-freezerNearDays", "-freezerUrgentDays", "-auditRetentionDays"],
            "methods": ["+getParam()", "+updateParam()", "+resetDefaults()"],
        },
        # 二层：三大具体角色子类
        {
            "id": "RegisteredUser", "name": "RegisteredUser",
            "x": 340, "y": 258,
            "attrs": ["-nickname", "-householdSize", "-allergies", "-reminderTime"],
            "methods": ["+register()", "+updatePreference()", "+setHouseholdSize()"],
        },
        {
            "id": "ContentAdmin", "name": "ContentAdmin",
            "x": 760, "y": 266,
            "attrs": ["-adminId"],
            "methods": ["+auditRecipe()"],
        },
        {
            "id": "SystemAdmin", "name": "SystemAdmin",
            "x": 1004, "y": 266,
            "attrs": ["-adminId"],
            "methods": ["+banOrUnbanUser()", "+configParam()", "+maintainDict()"],
        },
        # 三层核心业务簇（PreEntryItem / FoodItem / ShoppingItem / Recipe / FoodDictItem）
        {
            "id": "PreEntryItem", "name": "PreEntryItem",
            "x": 72, "y": 442,
            "attrs": ["-preId", "-rawName", "-itemType", "-quantity", "-price", "-purchaseDate", "-processStatus"],
            "methods": ["+syncFromBill()", "+autoClassify()", "+switchItemType()", "+confirmSplitSave()"],
        },
        {
            "id": "FoodItem", "name": "FoodItem",
            "x": 334, "y": 462,
            "attrs": ["-foodId", "-familySpaceId", "-name", "-category", "-storageZone", "-quantity", "-unit", "-price", "-purchaseDate", "-expireDate", "-status", "-overdueDays"],
            "methods": ["+calcRemainDays()", "+transitStatus()", "+consume()", "+markDiscarded()"],
        },
        {
            "id": "ShoppingItem", "name": "ShoppingItem",
            "x": 584, "y": 484,
            "attrs": ["-itemId", "-ingredientName", "-quantity", "-estimatedDays", "-reduceSuggest", "-buyStatus"],
            "methods": ["+genFromRecipes()", "+checkRateWarning()", "+convertToFridge()"],
        },
        {
            "id": "Recipe", "name": "Recipe",
            "x": 824, "y": 456,
            "attrs": ["-recipeId", "-title", "-ingredients", "-steps", "-auditStatus", "-isFeatured"],
            "methods": ["+matchByFridge()", "+extractIngredients()", "+updateStatus()"],
        },
        {
            "id": "FoodDictItem", "name": "FoodDictItem",
            "x": 1044, "y": 448,
            "attrs": ["-dictId", "-stdName", "-itemType", "-category", "-fridgeDefaultDays", "-freezerDefaultDays", "-dailyRatePerPerson", "-storageTip"],
            "methods": ["+matchByName()", "+getDefaultShelfLife()", "+saveDictItem()"],
        },
        # 四层消费、流转与月报闭环
        {
            "id": "ExpenseRecord", "name": "ExpenseRecord",
            "x": 78, "y": 756,
            "attrs": ["-expenseId", "-expenseType", "-category", "-amount", "-purchaseDate"],
            "methods": ["+recordExpense()", "+sumByMonth()"],
        },
        {
            "id": "ConsumptionLog", "name": "ConsumptionLog",
            "x": 344, "y": 782,
            "attrs": ["-logId", "-actionType", "-portionRatio", "-wasteAmount", "-usedDays", "-householdSize"],
            "methods": ["+recordFlow()", "+calcPerPersonRate()"],
        },
        {
            "id": "MonthlyReport", "name": "MonthlyReport",
            "x": 626, "y": 744,
            "attrs": ["-reportId", "-reportMonth", "-totalCost", "-foodCost", "-nonFoodCost", "-wasteCost", "-costWasteRate", "-utilRate", "-timelyRate", "-score"],
            "methods": ["+generateMonthly()", "+calcCategoryLoss()", "+pushReduceAdvice()"],
        },
    ]

    b = {c["id"]: auto_box(c, lh) for c in classes}

    rels = [
        # 顶层依赖（含微信登录与临期推送服务、全局系统配置）
        make_rel(b, "User", "WechatAuthService", "left", "right", "dep", s_off=-14),
        make_rel(b, "User", "SystemConfig", "right", "left", "dep"),

        # 泛化继承（RegisteredUser / ContentAdmin / SystemAdmin -> User）
        make_rel(b, "RegisteredUser", "User", "top", "bottom", "gen", s_off=18, d_off=-26),
        make_rel(b, "ContentAdmin", "User", "top", "bottom", "gen", s_off=-14, d_off=18),
        make_rel(b, "SystemAdmin", "User", "top", "right", "gen", s_off=-24, d_off=48),

        # 管理员职责关联（严格 RBAC 隔离）
        make_rel(b, "SystemAdmin", "SystemConfig", "top", "bottom", "assoc", s_off=10, d_off=24, m1="1", m2="1", m1_d=14, m1_p=12, m2_d=14, m2_p=-12),
        make_rel(b, "SystemAdmin", "FoodDictItem", "bottom", "top", "assoc", s_off=10, d_off=-20, m1="1", m2="0..*", m1_d=14, m1_p=-14, m2_d=14, m2_p=16),
        make_rel(b, "ContentAdmin", "Recipe", "bottom", "top", "assoc", s_off=6, d_off=-14, m1="1", m2="0..*", m1_d=14, m1_p=-14, m2_d=14, m2_p=16),

        # RegisteredUser 个人数据组合（1 : 0..*）
        make_rel(b, "RegisteredUser", "PreEntryItem", "left", "top", "comp", s_off=18, d_off=20, m1="1", m2="0..*", m1_d=20, m1_p=12, m2_d=15, m2_p=-16),
        make_rel(b, "RegisteredUser", "FoodItem", "bottom", "top", "comp", s_off=0, d_off=0, m1="1", m2="0..*", m1_d=19, m1_p=-14, m2_d=14, m2_p=17),
        make_rel(b, "RegisteredUser", "ShoppingItem", "right", "top", "comp", s_off=20, d_off=-20, m1="1", m2="0..*", m1_d=20, m1_p=-12, m2_d=16, m2_p=16),

        # 中层直连（预录入 -> 食材 <- 采购 <-> 菜谱）
        make_rel(b, "PreEntryItem", "FoodItem", "right", "left", "assoc", s_off=16, d_off=4, m1="0..1", m2="0..1", m1_d=18, m1_p=-11, m2_d=18, m2_p=11),
        make_rel(b, "ShoppingItem", "FoodItem", "left", "right", "dep", s_off=-4, d_off=10),
        make_rel(b, "Recipe", "ShoppingItem", "left", "right", "assoc", s_off=18, d_off=-4, m1="0..*", m2="0..*", m1_d=18, m1_p=-11, m2_d=18, m2_p=11),
        make_rel(b, "Recipe", "FoodItem", "bottom", "right", "dep", s_off=-32, d_off=82,
                 pts=[(b["Recipe"]["cx"] - 32, b["FoodItem"]["cy"] + 82)]),

        # 底层收支、流转、月报与反哺闭环
        make_rel(b, "PreEntryItem", "ExpenseRecord", "bottom", "top", "assoc", s_off=-12, d_off=-14, m1="1", m2="0..1", m1_d=14, m1_p=-14, m2_d=15, m2_p=16),
        make_rel(b, "FoodItem", "ExpenseRecord", "bottom", "top", "assoc", s_off=-56, d_off=36, m1="0..1", m2="0..1", m1_d=18, m1_p=-14, m2_d=18, m2_p=14),
        make_rel(b, "FoodItem", "ConsumptionLog", "bottom", "top", "aggr", s_off=4, d_off=-4, m1="1", m2="0..*", m1_d=19, m1_p=-14, m2_d=14, m2_p=17),
        make_rel(b, "ShoppingItem", "ConsumptionLog", "bottom", "top", "dep", s_off=-40, d_off=44),
        make_rel(b, "MonthlyReport", "ShoppingItem", "top", "bottom", "dep", s_off=-16, d_off=12),
        make_rel(b, "MonthlyReport", "ConsumptionLog", "left", "right", "dep", s_off=12, d_off=0),
        make_rel(b, "MonthlyReport", "ExpenseRecord", "bottom", "bottom", "dep",
                 pts=[(b["MonthlyReport"]["cx"], 990), (b["ExpenseRecord"]["cx"], 990)]),
        # FoodItem 查询标准保质期/耗速字典（沿最底外廊走线，零交叉）
        make_rel(b, "FoodItem", "FoodDictItem", "bottom", "bottom", "dep", s_off=-30, d_off=0,
                 pts=[(b["FoodItem"]["cx"] - 30, 742), (314, 742), (314, 1008), (b["FoodDictItem"]["cx"], 1008)]),
    ]

    check_geometry("cls_iter1", b, rels)

    return {
        "width": 1244,
        "height": 1030,
        "line_h": lh,
        "show_uml_legend": False,
        "show_iter2_legend": False,
        "classes": classes,
        "rels": rels,
    }


def build_iter2():
    lh = 13.4
    # 17 个分析类（在 Iter 1 零交叉拓扑上平滑扩展左侧 LLMService/AIRecipeRecord + 右侧 ReportTicket）
    classes = [
        # 顶层
        {
            "id": "WechatAuthService", "name": "WechatAuthService",
            "x": 224, "y": 38,
            "attrs": ["-appId", "-templateId", "-timeoutSec"],
            "methods": ["+code2Session()", "+sendExpireMsg()"],
        },
        {
            "id": "User", "name": "User", "abstract": True,
            "x": 524, "y": 22,
            "attrs": ["-userId", "-username", "-passwordHash", "-openId", "-failedCount", "-lockUntil", "-accountStatus"],
            "methods": ["+login()", "+logout()", "+verifyLockStatus()"],
        },
        {
            "id": "SystemConfig", "name": "SystemConfig",
            "x": 968, "y": 22,
            "attrs": ["-maxLoginAttempts", "-lockDurationMinutes", "-fridgeNearDays", "-fridgeUrgentDays", "-freezerNearDays", "-freezerUrgentDays", "-auditRetentionDays", "-llmDailyLimit"],
            "methods": ["+getParam()", "+updateParam()", "+resetDefaults()"],
        },
        # 左簇新增：AIRecipeRecord + LLMService
        {
            "id": "AIRecipeRecord", "name": "AIRecipeRecord",
            "x": 42, "y": 204,
            "attrs": ["-recordId", "-urgentSnapshot", "-householdSize", "-recipesContent", "-feedback"],
            "methods": ["+saveHistory()", "+reuseToShopping()", "+submitFeedback()"],
        },
        {
            "id": "LLMService", "name": "LLMService",
            "x": 42, "y": 398,
            "attrs": ["-mode", "-timeoutSec"],
            "methods": ["+recognizeReceipt()", "+generateRecipes()"],
        },
        # 二层：三大具体角色子类
        {
            "id": "RegisteredUser", "name": "RegisteredUser",
            "x": 384, "y": 256,
            "attrs": ["-nickname", "-householdSize", "-allergies", "-reminderTime"],
            "methods": ["+register()", "+updatePreference()", "+setHouseholdSize()", "+toggleFavorite()", "+submitRecipe()", "+reportRecipe()"],
        },
        {
            "id": "ContentAdmin", "name": "ContentAdmin",
            "x": 822, "y": 266,
            "attrs": ["-adminId"],
            "methods": ["+auditRecipe()", "+handleTicket()"],
        },
        {
            "id": "SystemAdmin", "name": "SystemAdmin",
            "x": 1068, "y": 266,
            "attrs": ["-adminId"],
            "methods": ["+banOrUnbanUser()", "+configParam()", "+maintainDict()"],
        },
        # 三层核心业务簇 + ReportTicket
        {
            "id": "PreEntryItem", "name": "PreEntryItem",
            "x": 116, "y": 540,
            "attrs": ["-preId", "-rawName", "-itemType", "-quantity", "-price", "-purchaseDate", "-processStatus", "-confidence"],
            "methods": ["+syncFromBill()", "+autoClassify()", "+switchItemType()", "+confirmSplitSave()", "+filterHallucination()"],
        },
        {
            "id": "FoodItem", "name": "FoodItem",
            "x": 390, "y": 516,
            "attrs": ["-foodId", "-familySpaceId", "-name", "-category", "-storageZone", "-quantity", "-unit", "-price", "-purchaseDate", "-expireDate", "-status", "-overdueDays"],
            "methods": ["+calcRemainDays()", "+transitStatus()", "+consume()", "+markDiscarded()"],
        },
        {
            "id": "ShoppingItem", "name": "ShoppingItem",
            "x": 642, "y": 538,
            "attrs": ["-itemId", "-ingredientName", "-quantity", "-estimatedDays", "-reduceSuggest", "-buyStatus"],
            "methods": ["+genFromRecipes()", "+checkRateWarning()", "+convertToFridge()"],
        },
        {
            "id": "Recipe", "name": "Recipe",
            "x": 878, "y": 496,
            "attrs": ["-recipeId", "-title", "-ingredients", "-steps", "-auditStatus", "-isFeatured", "-authorId", "-rejectReason"],
            "methods": ["+matchByFridge()", "+extractIngredients()", "+updateStatus()"],
        },
        {
            "id": "FoodDictItem", "name": "FoodDictItem",
            "x": 1110, "y": 462,
            "attrs": ["-dictId", "-stdName", "-itemType", "-category", "-fridgeDefaultDays", "-freezerDefaultDays", "-dailyRatePerPerson", "-storageTip"],
            "methods": ["+matchByName()", "+getDefaultShelfLife()", "+saveDictItem()"],
        },
        # 四层账单、流转、月报与举报工单
        {
            "id": "ExpenseRecord", "name": "ExpenseRecord",
            "x": 122, "y": 870,
            "attrs": ["-expenseId", "-expenseType", "-category", "-amount", "-purchaseDate"],
            "methods": ["+recordExpense()", "+sumByMonth()"],
        },
        {
            "id": "ConsumptionLog", "name": "ConsumptionLog",
            "x": 396, "y": 850,
            "attrs": ["-logId", "-actionType", "-portionRatio", "-wasteAmount", "-usedDays", "-householdSize"],
            "methods": ["+recordFlow()", "+calcPerPersonRate()"],
        },
        {
            "id": "MonthlyReport", "name": "MonthlyReport",
            "x": 668, "y": 808,
            "attrs": ["-reportId", "-reportMonth", "-totalCost", "-foodCost", "-nonFoodCost", "-wasteCost", "-costWasteRate", "-utilRate", "-timelyRate", "-score"],
            "methods": ["+generateMonthly()", "+calcCategoryLoss()", "+pushReduceAdvice()"],
        },
        {
            "id": "ReportTicket", "name": "ReportTicket",
            "x": 968, "y": 816,
            "attrs": ["-ticketId", "-reporterId", "-reason", "-ticketStatus", "-handleNote"],
            "methods": ["+submitReport()", "+handleTakedown()", "+dismissReport()"],
        },
    ]

    b = {c["id"]: auto_box(c, lh) for c in classes}

    rels = [
        # 顶层依赖
        make_rel(b, "User", "WechatAuthService", "left", "right", "dep", s_off=-14),
        make_rel(b, "User", "SystemConfig", "right", "left", "dep", d_off=-6),

        # 泛化继承
        make_rel(b, "RegisteredUser", "User", "top", "bottom", "gen", s_off=18, d_off=-26),
        make_rel(b, "ContentAdmin", "User", "top", "bottom", "gen", s_off=-14, d_off=18),
        make_rel(b, "SystemAdmin", "User", "top", "right", "gen", s_off=-24, d_off=48),

        # 管理员职责关联
        make_rel(b, "SystemAdmin", "SystemConfig", "top", "bottom", "assoc", s_off=10, d_off=24, m1="1", m2="1", m1_d=14, m1_p=12, m2_d=14, m2_p=-12),
        make_rel(b, "SystemAdmin", "FoodDictItem", "bottom", "top", "assoc", s_off=12, d_off=-20, m1="1", m2="0..*", m1_d=14, m1_p=-14, m2_d=14, m2_p=16),
        make_rel(b, "ContentAdmin", "Recipe", "bottom", "top", "assoc", s_off=-12, d_off=-12, m1="1", m2="0..*", m1_d=14, m1_p=-14, m2_d=14, m2_p=16),
        make_rel(b, "ContentAdmin", "ReportTicket", "right", "top", "assoc", s_off=14, d_off=18,
                 pts=[(1050, b["ContentAdmin"]["cy"] + 14), (1050, 770), (b["ReportTicket"]["cx"] + 18, 770)],
                 m1="1", m2="0..*", m1_d=16, m1_p=-12, m2_d=14, m2_p=16),
        make_rel(b, "ReportTicket", "Recipe", "top", "bottom", "assoc", s_off=-20, d_off=20, m1="0..*", m2="1", m1_d=15, m1_p=-16, m2_d=14, m2_p=14),

        # RegisteredUser 个人数据组合与社区关联
        make_rel(b, "RegisteredUser", "AIRecipeRecord", "left", "right", "comp", s_off=-30, d_off=12, m1="1", m2="0..*", m1_d=20, m1_p=12, m2_d=18, m2_p=-12),
        make_rel(b, "RegisteredUser", "PreEntryItem", "left", "top", "comp", s_off=48, d_off=34, m1="1", m2="0..*", m1_d=22, m1_p=12, m2_d=15, m2_p=-16),
        make_rel(b, "RegisteredUser", "FoodItem", "bottom", "top", "comp", s_off=4, d_off=-4, m1="1", m2="0..*", m1_d=19, m1_p=-14, m2_d=14, m2_p=17),
        make_rel(b, "RegisteredUser", "ShoppingItem", "right", "top", "comp", s_off=52, d_off=-20, m1="1", m2="0..*", m1_d=20, m1_p=-12, m2_d=16, m2_p=16),
        make_rel(b, "RegisteredUser", "Recipe", "right", "top", "assoc", s_off=14, d_off=-48,
                 m1="0..*", m2="0..*", m1_d=18, m1_p=-12, m2_d=22, m2_p=14),

        # LLMService 依赖与 AI 配菜复用
        make_rel(b, "LLMService", "AIRecipeRecord", "top", "bottom", "dep"),
        make_rel(b, "LLMService", "PreEntryItem", "bottom", "top", "dep", s_off=16, d_off=-32),
        make_rel(b, "AIRecipeRecord", "ShoppingItem", "left", "bottom", "dep", s_off=20, d_off=36,
                 pts=[(18, b["AIRecipeRecord"]["cy"] + 20), (18, 1078), (882, 1078), (882, 772), (b["ShoppingItem"]["cx"] + 36, 772)]),

        # 中层直连
        make_rel(b, "PreEntryItem", "FoodItem", "right", "left", "assoc", s_off=6, d_off=18, m1="0..1", m2="0..1", m1_d=18, m1_p=-11, m2_d=18, m2_p=11),
        make_rel(b, "ShoppingItem", "FoodItem", "left", "right", "dep", s_off=-4, d_off=12),
        make_rel(b, "Recipe", "ShoppingItem", "left", "right", "assoc", s_off=18, d_off=-4, m1="0..*", m2="0..*", m1_d=18, m1_p=-11, m2_d=18, m2_p=11),
        make_rel(b, "Recipe", "FoodItem", "bottom", "right", "dep", s_off=-38, d_off=82,
                 pts=[(b["Recipe"]["cx"] - 38, b["FoodItem"]["cy"] + 82)]),

        # 底层收支、流转、月报与反哺闭环
        make_rel(b, "PreEntryItem", "ExpenseRecord", "bottom", "top", "assoc", s_off=-10, d_off=-12, m1="1", m2="0..1", m1_d=14, m1_p=-14, m2_d=15, m2_p=16),
        make_rel(b, "FoodItem", "ExpenseRecord", "bottom", "top", "assoc", s_off=-56, d_off=36, m1="0..1", m2="0..1", m1_d=18, m1_p=-14, m2_d=18, m2_p=14),
        make_rel(b, "FoodItem", "ConsumptionLog", "bottom", "top", "aggr", s_off=4, d_off=-4, m1="1", m2="0..*", m1_d=19, m1_p=-14, m2_d=14, m2_p=17),
        make_rel(b, "ShoppingItem", "ConsumptionLog", "bottom", "top", "dep", s_off=-40, d_off=42),
        make_rel(b, "MonthlyReport", "ShoppingItem", "top", "bottom", "dep", s_off=-10, d_off=6),
        make_rel(b, "MonthlyReport", "ConsumptionLog", "left", "right", "dep", s_off=12, d_off=0),
        make_rel(b, "MonthlyReport", "ExpenseRecord", "bottom", "bottom", "dep",
                 pts=[(b["MonthlyReport"]["cx"], 1058), (b["ExpenseRecord"]["cx"], 1058)]),
        # FoodItem 查询标准保质期/耗速字典（沿最底外廊走线，零交叉）
        make_rel(b, "FoodItem", "FoodDictItem", "bottom", "bottom", "dep", s_off=-32, d_off=0,
                 pts=[(b["FoodItem"]["cx"] - 32, 814), (366, 814), (366, 1098), (b["FoodDictItem"]["cx"], 1098)]),
    ]

    check_geometry("cls_iter2", b, rels)

    return {
        "width": 1316,
        "height": 1120,
        "line_h": lh,
        "show_uml_legend": False,
        "show_iter2_legend": False,
        "classes": classes,
        "rels": rels,
    }


def main():
    items = [("cls_iter1", build_iter1()), ("cls_iter2", build_iter2())]
    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page(device_scale_factor=2.4)
        for name, spec in items:
            svg_text, w, h = render_class_diagram(spec)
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
