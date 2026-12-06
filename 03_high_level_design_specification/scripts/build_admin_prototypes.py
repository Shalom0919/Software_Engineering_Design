"""Generate 5 admin workbench HTML prototypes (1440x900) and render PNGs via headless Chrome/Edge."""
from pathlib import Path
import shutil
import subprocess

BASE = Path(__file__).resolve().parents[1]
ADMIN_DIR = BASE / "prototype" / "admin"
OUT_DIR = BASE / "figures" / "ui"

COMMON_CSS = """
*{box-sizing:border-box;margin:0;padding:0}
body{
  width:1440px;height:900px;overflow:hidden;
  font-family:"Microsoft YaHei","PingFang SC",system-ui,sans-serif;
  background:#F0F2F5;color:#1E293B;font-size:13px;line-height:1.5;
}
.app{display:flex;width:1440px;height:900px}
.sidebar{
  width:228px;background:#0F172A;color:#CBD5E1;display:flex;flex-direction:column;flex-shrink:0;
}
.brand{
  height:56px;padding:0 18px;display:flex;align-items:center;gap:10px;
  border-bottom:1px solid #1E293B;color:#fff;font-weight:700;font-size:15px;
}
.brand-badge{
  width:28px;height:28px;border-radius:7px;background:#2563EB;
  display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:700;color:#fff;
}
.role-tag{
  margin:14px 16px 8px;padding:7px 10px;border-radius:6px;
  font-size:12px;font-weight:600;display:flex;align-items:center;justify-content:space-between;
}
.role-sys{background:#1E3A8A;color:#DBEAFE}
.role-cnt{background:#065F46;color:#D1FAE5}
.menu{list-style:none;padding:6px 10px;display:flex;flex-direction:column;gap:4px}
.menu li{
  padding:10px 12px;border-radius:6px;font-size:13px;color:#94A3B8;
  display:flex;align-items:center;justify-content:space-between;
}
.menu li.active{background:#2563EB;color:#fff;font-weight:600}
.menu li.active-cnt{background:#059669;color:#fff;font-weight:600}
.menu-badge{
  background:#EF4444;color:#fff;font-size:11px;padding:1px 6px;border-radius:999px;font-weight:600;
}
.sidebar-foot{
  margin-top:auto;padding:14px 16px;border-top:1px solid #1E293B;font-size:11.5px;color:#64748B;
}
.main{flex:1;display:flex;flex-direction:column;min-width:0;overflow:hidden}
.topbar{
  height:56px;background:#fff;border-bottom:1px solid #E2E8F0;padding:0 24px;
  display:flex;align-items:center;justify-content:space-between;flex-shrink:0;
}
.crumb{font-size:14px;font-weight:600;color:#0F172A}
.crumb span{color:#64748B;font-weight:400;margin-right:6px}
.top-right{display:flex;align-items:center;gap:14px;font-size:12.5px;color:#475569}
.pill{padding:3px 10px;border-radius:999px;font-size:12px;font-weight:600}
.pill-blue{background:#EFF6FF;color:#1D4ED8;border:1px solid #BFDBFE}
.pill-green{background:#ECFDF5;color:#047857;border:1px solid #A7F3D0}
.pill-amber{background:#FFFBEB;color:#B45309;border:1px solid #FDE68A}
.pill-red{background:#FEF2F2;color:#B91C1C;border:1px solid #FECACA}
.pill-gray{background:#F1F5F9;color:#475569;border:1px solid #CBD5E1}
.content{flex:1;padding:18px 22px;display:flex;flex-direction:column;gap:14px;overflow:hidden}
.card{
  background:#fff;border:1px solid #E2E8F0;border-radius:8px;padding:16px 18px;
  box-shadow:0 1px 2px rgba(15,23,42,.03);
}
.card-title{
  font-size:14px;font-weight:700;color:#0F172A;margin-bottom:12px;
  display:flex;align-items:center;justify-content:space-between;
}
.toolbar{display:flex;align-items:center;gap:10px;margin-bottom:12px;flex-wrap:wrap}
.input,.select{
  height:32px;border:1px solid #CBD5E1;border-radius:6px;padding:0 10px;
  background:#fff;color:#334155;font-size:12.5px;display:inline-flex;align-items:center;
}
.input{min-width:200px;color:#64748B}
.select{min-width:126px;justify-content:space-between}
.btn{
  height:32px;padding:0 13px;border-radius:6px;font-size:12.5px;font-weight:600;
  display:inline-flex;align-items:center;justify-content:center;border:1px solid transparent;
}
.btn-primary{background:#2563EB;color:#fff}
.btn-green{background:#059669;color:#fff}
.btn-danger{background:#DC2626;color:#fff}
.btn-plain{background:#fff;border-color:#CBD5E1;color:#334155}
.btn-sm{height:26px;padding:0 9px;font-size:12px}
table{width:100%;border-collapse:collapse;font-size:12.5px}
th{
  background:#F8FAFC;color:#475569;font-weight:600;text-align:left;
  padding:9px 10px;border-bottom:1px solid #E2E8F0;white-space:nowrap;
}
td{padding:9px 10px;border-bottom:1px solid #F1F5F9;vertical-align:middle}
.kpi-row{display:grid;grid-template-columns:repeat(4,1fr);gap:14px}
.kpi{background:#fff;border:1px solid #E2E8F0;border-radius:8px;padding:12px 16px}
.kpi .label{font-size:12px;color:#64748B}
.kpi .val{font-size:22px;font-weight:700;color:#0F172A;margin-top:2px}
.kpi .sub{font-size:11.5px;color:#64748B;margin-top:2px}
.alert{
  padding:9px 14px;border-radius:6px;font-size:12.5px;display:flex;align-items:center;gap:8px;
}
.alert-info{background:#EFF6FF;border:1px solid #BFDBFE;color:#1E40AF}
.alert-warn{background:#FFFBEB;border:1px solid #FDE68A;color:#92400E}
.alert-err{background:#FEF2F2;border:1px solid #FECACA;color:#991B1B}
.split{display:grid;gap:14px}
.split-2{grid-template-columns:1.45fr 1fr}
.split-eq{grid-template-columns:1fr 1fr}
.modal-box{
  border:2px solid #93C5FD;background:#F8FAFC;border-radius:8px;padding:14px 16px;
}
.field{margin-bottom:10px}
.field label{display:block;font-size:12px;font-weight:600;color:#334155;margin-bottom:4px}
.textarea{
  width:100%;height:68px;border:1px solid #CBD5E1;border-radius:6px;padding:8px 10px;
  background:#fff;font-size:12.5px;color:#334155;
}
.mono{font-family:Consolas,"Courier New",monospace;font-size:12px}
.muted{color:#64748B}
.grid-form{display:grid;grid-template-columns:repeat(2,1fr);gap:12px 18px}
.param-item{
  border:1px solid #E2E8F0;border-radius:6px;padding:10px 12px;background:#FAFBFD;
}
.param-head{display:flex;justify-content:space-between;align-items:center;margin-bottom:6px}
.param-name{font-weight:600;color:#0F172A;font-size:13px}
.param-range{font-size:11.5px;color:#64748B}
.param-input-row{display:flex;align-items:center;gap:8px}
.param-val{
  width:96px;height:30px;border:1px solid #94A3B8;border-radius:5px;
  padding:0 10px;background:#fff;display:inline-flex;align-items:center;font-weight:700;color:#1D4ED8;
}
"""


def shell(role_type: str, active_idx: int, breadcrumb: str, body_html: str) -> str:
    if role_type == "sys":
        role_cls = "role-sys"
        role_label = "系统管理员工作台"
        role_code = "SYSTEM_ADMIN"
        menus = [
            ("账号风控管理", ""),
            ("全局参数热配（U10）", ""),
            ("食材与日用品字典", ""),
            ("安全审计日志（只读）", ""),
        ]
        act_cls = "active"
        admin_name = "sys_admin_01"
        iso_note = "权限边界：仅限风控、参数、字典与审计；禁止访问用户私人库存与账单。"
    else:
        role_cls = "role-cnt"
        role_label = "内容管理员工作台"
        role_code = "CONTENT_ADMIN"
        menus = [
            ("官方菜谱管理", ""),
            ("保鲜常识维护（U17）", ""),
            ("用户投稿审核", "6"),
            ("社区举报工单", "3"),
        ]
        act_cls = "active-cnt"
        admin_name = "content_admin_01"
        iso_note = "权限边界：仅限公开菜谱、保鲜常识、投稿审核与举报；禁止接触私人数据。"

    menu_html = []
    for i, (label, badge) in enumerate(menus):
        cls = f' class="{act_cls}"' if i == active_idx else ""
        b = f'<span class="menu-badge">{badge}</span>' if badge else ""
        menu_html.append(f"<li{cls}><span>{label}</span>{b}</li>")

    return f"""<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><style>{COMMON_CSS}</style></head>
<body><div class="app">
  <aside class="sidebar">
    <div class="brand"><div class="brand-badge">鲜</div><span>鲜厨管家 · 管理后台</span></div>
    <div class="role-tag {role_cls}"><span>{role_label}</span><span class="mono">{role_code}</span></div>
    <ul class="menu">{''.join(menu_html)}</ul>
    <div class="sidebar-foot">{iso_note}</div>
  </aside>
  <div class="main">
    <header class="topbar">
      <div class="crumb"><span>{role_label} /</span>{breadcrumb}</div>
      <div class="top-right">
        <span class="pill {'pill-blue' if role_type=='sys' else 'pill-green'}">东八区 Asia/Shanghai</span>
        <span>当前账号：<strong class="mono">{admin_name}</strong></span>
        <span class="btn btn-plain btn-sm">退出登录</span>
      </div>
    </header>
    <main class="content">{body_html}</main>
  </div>
</div></body></html>"""


PAGES = {
    "admin01_users": shell(
        "sys", 0, "账号风控管理（UC-03）",
        """
        <div class="kpi-row">
          <div class="kpi"><div class="label">注册用户总数</div><div class="val">1,248</div><div class="sub">普通用户 1,244 / 管理员 4</div></div>
          <div class="kpi"><div class="label">当前临时锁定（LOCKED）</div><div class="val" style="color:#B45309">7</div><div class="sub">由 K_max=5、T_lock=15min 触发</div></div>
          <div class="kpi"><div class="label">已封禁账号（BANNED）</div><div class="val" style="color:#DC2626">3</div><div class="sub">封禁即递增 session_version 吊销会话</div></div>
          <div class="kpi"><div class="label">今日风控审计事件</div><div class="val">42</div><div class="sub">全部同事务写入 audit_log</div></div>
        </div>
        <div class="split split-2" style="flex:1">
          <div class="card">
            <div class="card-title"><span>用户账号与风控状态列表</span><span class="muted">接口：API-SYS-01 / API-SYS-02</span></div>
            <div class="toolbar">
              <div class="input">搜索用户名 / user_id...</div>
              <div class="select"><span>角色：全部</span><span>▾</span></div>
              <div class="select"><span>状态：全部</span><span>▾</span></div>
              <span class="btn btn-primary">查询</span>
              <span class="btn btn-plain">重置</span>
            </div>
            <table>
              <thead><tr><th>user_id</th><th>用户名</th><th>角色</th><th>状态</th><th>失败次数 / 锁定至</th><th>操作</th></tr></thead>
              <tbody>
                <tr><td class="mono">10042</td><td class="mono">zhang_wei</td><td>USER</td><td><span class="pill pill-green">NORMAL</span></td><td>0 / —</td><td><span class="btn btn-danger btn-sm">封禁</span></td></tr>
                <tr style="background:#FEF2F2"><td class="mono">10089</td><td class="mono">spam_bot99</td><td>USER</td><td><span class="pill pill-amber">LOCKED</span></td><td>5 / 2026-12-05 00:55</td><td><span class="btn btn-danger btn-sm">封禁</span> <span class="btn btn-plain btn-sm">解锁</span></td></tr>
                <tr><td class="mono">10015</td><td class="mono">li_mei</td><td>USER</td><td><span class="pill pill-red">BANNED</span></td><td>0 / —</td><td><span class="btn btn-green btn-sm">解封</span></td></tr>
                <tr><td class="mono">10002</td><td class="mono">content_admin_01</td><td>CONTENT_ADMIN</td><td><span class="pill pill-green">NORMAL</span></td><td>0 / —</td><td><span class="btn btn-danger btn-sm">封禁</span></td></tr>
                <tr><td class="mono">10001</td><td class="mono">sys_admin_01</td><td>SYSTEM_ADMIN</td><td><span class="pill pill-green">NORMAL</span></td><td>0 / —</td><td><span class="btn btn-plain btn-sm" style="opacity:.45">禁止自封禁</span></td></tr>
              </tbody>
            </table>
          </div>
          <div class="modal-box">
            <div class="card-title"><span>封禁账号确认弹窗（示例：#10089）</span><span class="pill pill-red">高危操作</span></div>
            <div class="alert alert-warn" style="margin-bottom:12px">封禁提交后将立即递增 session_version 并删除该用户在 Redis 的全部会话令牌，同时写入不可篡改审计日志。</div>
            <div class="field"><label>目标账号</label><div class="input" style="width:100%;color:#0F172A">10089（spam_bot99 · 普通用户）</div></div>
            <div class="field"><label>封禁原因（必填，不少于 5 字）</label><div class="textarea">多次恶意刷取菜谱举报接口并触发密码暴力尝试，经核实予以封禁处理。</div></div>
            <div class="alert alert-err" style="margin-bottom:12px">系统防误操作校验：若目标为当前登录管理员自身（#10001），后端返回 403 / 22001“禁止封禁当前登录管理员账号”。</div>
            <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:8px">
              <span class="btn btn-plain">取消</span>
              <span class="btn btn-danger">确认封禁并吊销会话</span>
            </div>
          </div>
        </div>
        """
    ),
    "admin02_sysconfig": shell(
        "sys", 1, "全局参数热配（UC-03 / U9 / U10）",
        """
        <div class="alert alert-info">MySQL 为准，保存时与 audit_log 同事务提交，提交成功后立即刷新 Redis 热缓存（U9）；算法常数与外部接口超时（3s/8s）置于应用配置文件，不在此处硬编码（U10）。</div>
        <div class="card" style="flex:1;display:flex;flex-direction:column;justify-content:space-between">
          <div>
            <div class="card-title"><span>system_config 预置 10 项可热配参数</span><span class="muted">接口：API-SYS-03 / API-SYS-04</span></div>
            <div class="grid-form">
              <div class="param-item"><div class="param-head"><span class="param-name">连续密码错误上限（K_max）</span><span class="mono muted">maxLoginAttempts</span></div><div class="param-input-row"><div class="param-val">5</div><span>次</span><span class="param-range">合法范围：3 ～ 10</span></div></div>
              <div class="param-item"><div class="param-head"><span class="param-name">临时锁定时长（T_lock）</span><span class="mono muted">lockDurationMinutes</span></div><div class="param-input-row"><div class="param-val">15</div><span>分钟</span><span class="param-range">合法范围：5 ～ 120</span></div></div>
              <div class="param-item"><div class="param-head"><span class="param-name">冷藏与常温：接近临期阈值</span><span class="mono muted">fridgeNearDays</span></div><div class="param-input-row"><div class="param-val">3</div><span>天</span><span class="param-range">合法范围：1 ～ 90（U3 常温共用）</span></div></div>
              <div class="param-item"><div class="param-head"><span class="param-name">冷藏与常温：临期阈值</span><span class="mono muted">fridgeUrgentDays</span></div><div class="param-input-row"><div class="param-val">1</div><span>天</span><span class="param-range">0 ～ 89 且严格小于接近临期阈值</span></div></div>
              <div class="param-item"><div class="param-head"><span class="param-name">冷冻室：接近临期阈值</span><span class="mono muted">freezerNearDays</span></div><div class="param-input-row"><div class="param-val">7</div><span>天</span><span class="param-range">合法范围：1 ～ 90</span></div></div>
              <div class="param-item"><div class="param-head"><span class="param-name">冷冻室：临期阈值</span><span class="mono muted">freezerUrgentDays</span></div><div class="param-input-row"><div class="param-val">3</div><span>天</span><span class="param-range">0 ～ 89 且严格小于接近临期阈值</span></div></div>
              <div class="param-item"><div class="param-head"><span class="param-name">大模型每日调用上限（Iter 2）</span><span class="mono muted">llmDailyLimit</span></div><div class="param-input-row"><div class="param-val">10</div><span>次/人</span><span class="param-range">0 ～ 100（0 表示关闭，小票与配菜共用 U4）</span></div></div>
              <div class="param-item"><div class="param-head"><span class="param-name">审计日志在线保留天数</span><span class="mono muted">auditRetentionDays</span></div><div class="param-input-row"><div class="param-val">90</div><span>天</span><span class="param-range">合法范围：90 ～ 3650（超期运维归档 COS）</span></div></div>
              <div class="param-item"><div class="param-head"><span class="param-name">已确认预录入记录保留天数</span><span class="mono muted">preEntryArchiveDays</span></div><div class="param-input-row"><div class="param-val">180</div><span>天</span><span class="param-range">合法范围：30 ～ 3650（J4 每日 04:00 清理）</span></div></div>
              <div class="param-item"><div class="param-head"><span class="param-name">小票原图 COS 保留天数</span><span class="mono muted">receiptImageRetentionDays</span></div><div class="param-input-row"><div class="param-val">30</div><span>天</span><span class="param-range">合法范围：7 ～ 365（J4 每日 04:00 清理）</span></div></div>
            </div>
          </div>
          <div style="display:flex;align-items:center;justify-content:space-between;padding-top:12px;border-top:1px solid #E2E8F0">
            <span class="muted">上次热更新：2026-12-04 18:20:11 · 操作人 sys_admin_01 · Redis 缓存已同步</span>
            <div style="display:flex;gap:10px">
              <span class="btn btn-plain">恢复出厂默认</span>
              <span class="btn btn-primary">校验并保存热更新</span>
            </div>
          </div>
        </div>
        """
    ),
    "admin03_dict_audit": shell(
        "sys", 2, "食材与日用品字典管理 & 安全审计日志（UC-03 / U3 / U11 / U27）",
        """
        <div class="card">
          <div class="card-title"><span>标准食材与日用品分类字典（food_dict_item，不含保鲜常识 U17）</span><div><span class="btn btn-primary btn-sm">+ 新增词条</span></div></div>
          <div class="toolbar">
            <div class="input">搜索标准名称...</div>
            <div class="select"><span>类型：FOOD / NON_FOOD</span><span>▾</span></div>
            <div class="select"><span>品类：11 个共用品类</span><span>▾</span></div>
            <span class="btn btn-primary btn-sm">查询</span>
          </div>
          <table>
            <thead><tr><th>dict_id</th><th>标准名称</th><th>类型</th><th>品类（U25）</th><th>默认分区（U27）</th><th>冷藏/冷冻/常温(天)</th><th>基本单位</th><th>人均日耗速</th><th>操作</th></tr></thead>
            <tbody>
              <tr><td class="mono">101</td><td>巴氏鲜奶</td><td><span class="pill pill-green">FOOD</span></td><td class="mono">EGG_DAIRY</td><td>FRIDGE</td><td>7 / 30 / 空(U3手填)</td><td>ml</td><td class="mono">250.0000</td><td><span class="btn btn-plain btn-sm">编辑</span></td></tr>
              <tr><td class="mono">102</td><td>新鲜鸡蛋</td><td><span class="pill pill-green">FOOD</span></td><td class="mono">EGG_DAIRY</td><td>FRIDGE</td><td>30 / — / 14</td><td>个</td><td class="mono">1.5000</td><td><span class="btn btn-plain btn-sm">编辑</span></td></tr>
              <tr><td class="mono">103</td><td>猪里脊肉</td><td><span class="pill pill-green">FOOD</span></td><td class="mono">MEAT</td><td>FREEZER</td><td>3 / 90 / 空</td><td>g</td><td class="mono">120.0000</td><td><span class="btn btn-plain btn-sm">编辑</span></td></tr>
              <tr><td class="mono">201</td><td>抽取式餐巾纸</td><td><span class="pill pill-gray">NON_FOOD</span></td><td class="mono">HOUSEHOLD</td><td>—</td><td>— / — / —</td><td>—</td><td class="mono">—</td><td><span class="btn btn-plain btn-sm">编辑</span></td></tr>
            </tbody>
          </table>
        </div>
        <div class="card" style="flex:1">
          <div class="card-title"><span>不可篡改安全审计日志（audit_log · 应用账号仅 INSERT / SELECT，无删除编辑按钮 U11）</span><span class="pill pill-blue">只读检索</span></div>
          <div class="toolbar">
            <div class="input">按 traceId / operator_id 检索...</div>
            <div class="select"><span>动作：全部审计事件</span><span>▾</span></div>
            <div class="select"><span>时间：近 7 天</span><span>▾</span></div>
            <span class="btn btn-primary btn-sm">检索</span>
          </div>
          <table>
            <thead><tr><th>时间（Asia/Shanghai）</th><th>traceId</th><th>操作人</th><th>动作编码</th><th>目标对象</th><th>变更摘要（已脱敏）</th><th>结果</th></tr></thead>
            <tbody>
              <tr><td class="mono">2026-12-04 20:15:08</td><td class="mono">tr-8f2a9c</td><td class="mono">sys_admin_01</td><td class="mono">CONFIG_UPDATE</td><td class="mono">fridgeNearDays</td><td>3 -&gt; 4（提交后已刷新 Redis）</td><td><span class="pill pill-green">SUCCESS</span></td></tr>
              <tr><td class="mono">2026-12-04 19:42:31</td><td class="mono">tr-7b1e04</td><td class="mono">sys_admin_01</td><td class="mono">USER_BAN</td><td class="mono">user:10015</td><td>NORMAL -&gt; BANNED, session_version+1</td><td><span class="pill pill-green">SUCCESS</span></td></tr>
              <tr><td class="mono">2026-12-04 19:10:12</td><td class="mono">tr-6c4d19</td><td class="muted">匿名</td><td class="mono">LOGIN_LOCKED</td><td class="mono">user:10089</td><td>failed_count=5 触发锁定 15 分钟</td><td><span class="pill pill-red">FAIL</span></td></tr>
            </tbody>
          </table>
        </div>
        """
    ),
    "admin04_recipe_tips": shell(
        "cnt", 0, "官方菜谱管理与保鲜常识维护（UC-12 / U17 / U25 / U26）",
        """
        <div class="alert alert-info">依据基线决策 U17：食材保鲜常识（freshness_tip）归内容管理员在本工作台维护，可空关联标准字典项；已发布菜谱与保鲜常识允许游客匿名浏览（U29）。</div>
        <div class="split split-eq" style="flex:1">
          <div class="card">
            <div class="card-title"><span>官方公开菜谱管理（recipe · source=OFFICIAL）</span><span class="btn btn-green btn-sm">+ 新增官方菜谱</span></div>
            <div class="toolbar">
              <div class="input" style="min-width:160px">搜索菜谱标题...</div>
              <div class="select"><span>标签：快手菜/素菜</span><span>▾</span></div>
              <span class="btn btn-green btn-sm">筛选</span>
            </div>
            <table>
              <thead><tr><th>标题与分类标签（U25）</th><th>份数 / 时长</th><th>状态</th><th>首页精选</th><th>操作</th></tr></thead>
              <tbody>
                <tr><td><strong>番茄炒蛋</strong><br><span class="muted">快手菜 · 家常菜（主料2 / 调料3）</span></td><td>2人 / 10min</td><td><span class="pill pill-green">PUBLISHED</span></td><td><span class="pill pill-amber">精选</span></td><td><span class="btn btn-plain btn-sm">编辑</span> <span class="btn btn-plain btn-sm">下架</span></td></tr>
                <tr><td><strong>蚂蚁上树</strong><br><span class="muted">下饭菜 · 猪肉（含葱姜蒜调料）</span></td><td>2人 / 15min</td><td><span class="pill pill-green">PUBLISHED</span></td><td><span class="pill pill-gray">普通</span></td><td><span class="btn btn-plain btn-sm">编辑</span> <span class="btn btn-plain btn-sm">设精选</span></td></tr>
                <tr><td><strong>清炒西兰花</strong><br><span class="muted">素菜 · 减脂（用量可空=适量 U26）</span></td><td>2人 / 8min</td><td><span class="pill pill-green">PUBLISHED</span></td><td><span class="pill pill-amber">精选</span></td><td><span class="btn btn-plain btn-sm">编辑</span> <span class="btn btn-plain btn-sm">下架</span></td></tr>
                <tr><td><strong>冬瓜排骨汤</strong><br><span class="muted">汤羹 · 4人基准份</span></td><td>4人 / 45min</td><td><span class="pill pill-gray">DRAFT</span></td><td>—</td><td><span class="btn btn-green btn-sm">发布</span></td></tr>
              </tbody>
            </table>
          </div>
          <div class="card">
            <div class="card-title"><span>保鲜常识维护（freshness_tip · U17）</span><span class="btn btn-green btn-sm">+ 新增常识</span></div>
            <div class="toolbar">
              <div class="input" style="min-width:160px">搜索常识标题或关联字典...</div>
              <div class="select"><span>状态：全部</span><span>▾</span></div>
              <span class="btn btn-green btn-sm">筛选</span>
            </div>
            <table>
              <thead><tr><th>常识标题</th><th>关联字典项</th><th>发布状态</th><th>操作</th></tr></thead>
              <tbody>
                <tr><td><strong>绿叶菜如何保持 5 天不发黄</strong><br><span class="muted">厨房纸吸干表面水分后竖放冷藏室抽屉…</span></td><td class="mono">dict:108 菠菜</td><td><span class="pill pill-green">已发布</span></td><td><span class="btn btn-plain btn-sm">编辑</span> <span class="btn btn-plain btn-sm">撤回</span></td></tr>
                <tr><td><strong>鲜肉分装冷冻防串味指南</strong><br><span class="muted">按单餐份量分袋挤净空气，标注购买日…</span></td><td class="mono">dict:103 猪里脊</td><td><span class="pill pill-green">已发布</span></td><td><span class="btn btn-plain btn-sm">编辑</span> <span class="btn btn-plain btn-sm">撤回</span></td></tr>
                <tr><td><strong>常温蔬果避光通风存放原则</strong><br><span class="muted">土豆与洋葱分开存放，避免相互催熟…</span></td><td class="muted">通用（dict_id 空）</td><td><span class="pill pill-green">已发布</span></td><td><span class="btn btn-plain btn-sm">编辑</span> <span class="btn btn-plain btn-sm">撤回</span></td></tr>
                <tr><td><strong>开封巴氏奶二次密封要点</strong><br><span class="muted">草稿：待补充冷链温度区间建议…</span></td><td class="mono">dict:101 巴氏鲜奶</td><td><span class="pill pill-gray">草稿</span></td><td><span class="btn btn-green btn-sm">发布</span></td></tr>
              </tbody>
            </table>
          </div>
        </div>
        """
    ),
    "admin05_audit_tickets": shell(
        "cnt", 3, "用户投稿审核与社区举报工单处置（UC-12 · Iter 2）",
        """
        <div class="alert alert-err">并发乐观锁冲突示例（HTTP 409 / 52001）：若另一位内容管理员已先处置同一菜谱或工单（version 变更），本页立即提示“该内容已被其他管理员处理，请刷新列表”，阻止覆盖审批。</div>
        <div class="split split-2" style="flex:1">
          <div style="display:flex;flex-direction:column;gap:14px">
            <div class="card">
              <div class="card-title"><span>待审核用户投稿队列（recipe · audit_status=PENDING）</span><span class="pill pill-amber">待审 6 条</span></div>
              <table>
                <thead><tr><th>recipe_id / 版本</th><th>菜谱标题与作者</th><th>配图 / 食材</th><th>提交时间</th><th>操作</th></tr></thead>
                <tbody>
                  <tr><td class="mono">#5021 (v1)</td><td><strong>蒜蓉油麦菜</strong> · user:10214</td><td>2 张 COS 图 / 5 项</td><td class="mono">12-04 21:10</td><td><span class="btn btn-green btn-sm">通过</span> <span class="btn btn-danger btn-sm">驳回</span></td></tr>
                  <tr><td class="mono">#5022 (v0)</td><td><strong>空气炸锅烤鸡翅</strong> · user:10305</td><td>3 张 COS 图 / 6 项</td><td class="mono">12-04 21:38</td><td><span class="btn btn-green btn-sm">通过</span> <span class="btn btn-danger btn-sm">驳回</span></td></tr>
                </tbody>
              </table>
            </div>
            <div class="card" style="flex:1">
              <div class="card-title"><span>社区违规举报工单列表（report_ticket）</span><span class="pill pill-red">待处理 3 条</span></div>
              <table>
                <thead><tr><th>工单 / 版本</th><th>被举报菜谱</th><th>举报人</th><th>举报原因</th><th>状态</th><th>操作</th></tr></thead>
                <tbody>
                  <tr style="background:#FFFBEB"><td class="mono">#T-809 (v0)</td><td>#4812 极速生腌虾</td><td class="mono">user:10112</td><td>食材处理存在食品安全隐患，图文不符</td><td><span class="pill pill-amber">OPEN</span></td><td><span class="btn btn-primary btn-sm">处置中</span></td></tr>
                  <tr><td class="mono">#T-810 (v0)</td><td>#4905 懒人焖饭</td><td class="mono">user:10288</td><td>步骤缺失关键配料比例</td><td><span class="pill pill-amber">OPEN</span></td><td><span class="btn btn-plain btn-sm">查看</span></td></tr>
                  <tr><td class="mono">#T-805 (v1)</td><td>#4770 家常红烧肉</td><td class="mono">user:10091</td><td>重复搬运广告引流</td><td><span class="pill pill-red">UPHELD</span></td><td><span class="muted">已下架</span></td></tr>
                </tbody>
              </table>
            </div>
          </div>
          <div class="modal-box">
            <div class="card-title"><span>举报工单处置面板（#T-809 · version=0）</span><span class="pill pill-amber">乐观锁校验</span></div>
            <div class="field"><label>被举报菜谱</label><div class="input" style="width:100%;color:#0F172A">#4812 极速生腌虾（作者 user:10402 · 当前 PUBLISHED）</div></div>
            <div class="field"><label>举报事实</label><div class="input" style="width:100%;color:#0F172A">未说明海鲜安全处理步骤且配图与正文严重不符</div></div>
            <div class="field"><label>处理意见 / 驳回或下架原因（核实下架必填，不少于 5 字）</label><div class="textarea">经核实菜谱存在生食海鲜安全风险且配图与步骤不符，依据社区规范予以违规下架并通知作者。</div></div>
            <div class="alert alert-info" style="margin-bottom:12px">点击“核实并下架”将在单事务内：校验工单与菜谱 version -&gt; 菜谱置 TAKEN_DOWN -&gt; 工单置 UPHELD -&gt; 向作者与举报人写入站内 notification。</div>
            <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:8px">
              <span class="btn btn-plain">举报不实关闭</span>
              <span class="btn btn-danger">核实违规并联动下架</span>
            </div>
          </div>
        </div>
        """
    ),
}


def find_browser() -> str:
    candidates = [
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    ]
    for c in candidates:
        if Path(c).is_file():
            return c
    for name in ("chrome", "msedge"):
        found = shutil.which(name)
        if found:
            return found
    raise SystemExit("Chrome or Edge not found for rendering admin prototypes.")


def main():
    ADMIN_DIR.mkdir(parents=True, exist_ok=True)
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    browser = find_browser()
    for key, html in PAGES.items():
        html_path = ADMIN_DIR / f"{key}.html"
        png_path = OUT_DIR / f"{key}.png"
        html_path.write_text(html, encoding="utf-8")
        subprocess.run(
            [
                browser,
                "--headless=new",
                "--disable-gpu",
                "--hide-scrollbars",
                "--window-size=1440,900",
                "--force-device-scale-factor=2",
                f"--screenshot={png_path}",
                html_path.as_uri(),
            ],
            check=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
        )
        print(f"Rendered {png_path.name} ({png_path.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
