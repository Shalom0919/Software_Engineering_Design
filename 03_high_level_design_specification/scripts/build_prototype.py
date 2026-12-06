"""把 prototype/screens/*.dc.html 打包成一个可离线打开的原型网页，并可导出每页 PNG。

用法（在仓库根目录）：
    python 03_high_level_design_specification/scripts/build_prototype.py          # 只生成网页
    python 03_high_level_design_specification/scripts/build_prototype.py --png    # 同时导出 figures/ui/*.png（需 Playwright Chromium）
"""
import argparse
import json
import pathlib
import re
import sys

HERE = pathlib.Path(__file__).resolve().parents[1]
SRC = HERE / "prototype" / "screens"
OUT = HERE / "prototype" / "鲜厨管家小程序原型.html"
PNG_DIR = HERE / "figures" / "ui"

# (文件名, 页面名, 分组, PNG 文件名)
SCREENS = [
    ("Login", "登录", "冰箱库存与入库", "mp01_login"),
    ("Main", "冰箱首页", "冰箱库存与入库", "mp02_fridge"),
    ("AddItem", "手动入库", "冰箱库存与入库", "mp03_add_item"),
    ("PreEntry", "预录入复核", "冰箱库存与入库", "mp04_pre_entry"),
    ("Tonight", "今晚吃什么", "菜谱规划与采购清单", "mp05_tonight"),
    ("Recipe", "菜谱详情", "菜谱规划与采购清单", "mp06_recipe"),
    ("AiChef", "AI 配菜", "菜谱规划与采购清单", "mp07_ai_chef"),
    ("Shopping", "采购清单", "菜谱规划与采购清单", "mp08_shopping"),
    ("Discover", "发现", "发现、我的与月报", "mp09_discover"),
    ("Me", "我的", "发现、我的与月报", "mp10_me"),
    ("Report", "月度报告", "发现、我的与月报", "mp11_report"),
]

RUNTIME = r"""
class DCLogic {
  constructor(props) { this.props = props || {}; this.state = {}; }
  setState(p) {
    const patch = typeof p === 'function' ? p(this.state, this.props) : p;
    this.state = Object.assign({}, this.state, patch);
    App.schedule();
  }
  forceUpdate() { App.schedule(); }
}
const SCREENS = {};
const HOLE = /\{\{\s*([^}]+?)\s*\}\}/g;
const SVGNS = 'http://www.w3.org/2000/svg';
const BOOL = new Set(['checked', 'disabled', 'selected', 'hidden', 'readonly', 'required']);
function lookup(path, scope) {
  path = path.trim();
  if (path === 'true') return true;
  if (path === 'false') return false;
  if (path === 'null') return null;
  if (/^-?\d+(\.\d+)?$/.test(path)) return Number(path);
  const parts = path.split('.');
  let v = scope[parts[0]];
  for (let i = 1; i < parts.length; i++) { if (v == null) return undefined; v = v[parts[i]]; }
  return v;
}
function whole(s) { const m = /^\s*\{\{\s*([^}]+?)\s*\}\}\s*$/.exec(s || ''); return m ? m[1] : null; }
function interp(s, scope) { return s.replace(HOLE, (_, p) => { const v = lookup(p, scope); return v == null ? '' : String(v); }); }
function build(node, scope, inSvg, out) {
  if (node.nodeType === 3) { out.push(document.createTextNode(interp(node.nodeValue, scope))); return; }
  if (node.nodeType !== 1) return;
  const tag = node.localName;
  if (tag === 'sc-for') {
    const lp = whole(node.getAttribute('list'));
    const list = lp ? lookup(lp, scope) : [];
    const as = node.getAttribute('as') || 'item';
    (list || []).forEach((it, i) => {
      const s = Object.create(scope); s[as] = it; s.$index = i;
      node.childNodes.forEach((c) => build(c, s, inSvg, out));
    });
    return;
  }
  if (tag === 'sc-if') {
    const p = whole(node.getAttribute('value'));
    if (p && lookup(p, scope)) node.childNodes.forEach((c) => build(c, scope, inSvg, out));
    return;
  }
  const svg = inSvg || tag === 'svg';
  const el = svg ? document.createElementNS(SVGNS, tag) : document.createElement(tag);
  for (const a of Array.from(node.attributes)) {
    const n = a.name, v = a.value, w = whole(v);
    if (n.indexOf('hint-') === 0) continue;
    if (n.indexOf('on') === 0 && w) {
      const fn = lookup(w, scope);
      if (typeof fn === 'function') el.addEventListener(n.slice(2), (e) => fn(e));
      continue;
    }
    if (BOOL.has(n) && w) {
      const b = lookup(w, scope);
      if (b === true || b === 'true') { el.setAttribute(n, ''); if (n in el) el[n] = true; }
      continue;
    }
    el.setAttribute(n, interp(v, scope));
  }
  node.childNodes.forEach((c) => { const arr = []; build(c, scope, svg, arr); arr.forEach((x) => el.appendChild(x)); });
  out.push(el);
}
// 每次 setState 都会整屏重建 DOM，下面几项负责把重建对键盘和读屏用户的影响抵消掉：
// 恢复焦点、弹层（移入焦点、背景 inert、Esc 关闭、关闭后焦点回到触发处）、
// 标签页和单选组的方向键与 roving tabindex、把 data-live 文字送进页面上常驻的播报区。
const FOCUSABLE = 'a[href],button,input,select,textarea,[tabindex]';
const $ = (id) => document.getElementById(id);
function focusables() {
  return [$('phone'), $('demo')].flatMap((s) => Array.from(s.querySelectorAll(FOCUSABLE)));
}
function keyOf(el) {
  return [el.tagName, el.getAttribute('aria-label') || '', el.getAttribute('name') || '', (el.textContent || '').trim().slice(0, 40)].join('|');
}
const App = {
  cur: null, inst: {}, pending: false, opener: null, live: new Set(),
  go(name, moveFocus) {
    if (!SCREENS[name]) name = 'Main';
    this.cur = name;
    if (!this.inst[name]) this.inst[name] = new SCREENS[name]({});
    if (location.hash !== '#' + name) history.replaceState(null, '', '#' + name);
    document.querySelectorAll('[data-go]').forEach((b) => b.setAttribute('aria-current', b.dataset.go === name ? 'page' : 'false'));
    this.opener = null;
    this.render(true);
    if (moveFocus) {
      const h = $('phone').querySelector('h1');
      if (h) { h.setAttribute('tabindex', '-1'); h.focus({ preventScroll: true }); }
    }
  },
  schedule() {
    if (this.pending) return;
    this.pending = true;
    requestAnimationFrame(() => { this.pending = false; this.render(false); });
  },
  render(fresh) {
    const phone = $('phone'), demo = $('demo');
    const old = fresh ? [] : Array.from(phone.querySelectorAll('*')).map((e) => e.scrollTop);
    const before = focusables();
    const fi = fresh ? -1 : before.indexOf(document.activeElement);
    const focus = fi > -1 ? { k: keyOf(before[fi]), i: fi } : null;
    const hadDialog = !fresh && !!phone.querySelector('[role=dialog]');
    const vals = this.inst[this.cur].renderVals() || {};
    const scope = Object.assign(Object.create(null), vals);
    const frag = document.createDocumentFragment();
    $('tpl-' + this.cur).content.childNodes.forEach((c) => {
      const arr = []; build(c, scope, false, arr); arr.forEach((x) => frag.appendChild(x));
    });
    phone.replaceChildren(frag);
    const demos = Array.from(phone.querySelectorAll('[data-demo]'));
    demo.replaceChildren(...demos);
    $('demo-box').hidden = demos.length === 0;
    if (!fresh) Array.from(phone.querySelectorAll('*')).forEach((e, i) => { if (old[i]) e.scrollTop = old[i]; });
    this.roving();
    const dlg = phone.querySelector('[role=dialog]');
    if (dlg) {
      const ov = dlg.closest('[data-overlay]') || dlg;
      Array.from(ov.parentElement.children).forEach((c) => { if (c !== ov && c.localName !== 'style') c.inert = true; });
    }
    if (dlg && !hadDialog) {
      this.opener = focus;
      const t = dlg.querySelector(FOCUSABLE);
      if (t) t.focus({ preventScroll: true });
    } else if (!dlg && hadDialog) {
      this.restore(this.opener);
      this.opener = null;
    } else if (focus && !phone.contains(document.activeElement) && !demo.contains(document.activeElement)) {
      this.restore(focus);
    }
    this.announce(fresh);
  },
  restore(f) {
    if (!f) return;
    const list = focusables();
    const same = list.filter((e) => keyOf(e) === f.k);
    const t = same.length
      ? same.reduce((a, b) => (Math.abs(list.indexOf(b) - f.i) < Math.abs(list.indexOf(a) - f.i) ? b : a))
      : list[Math.min(f.i, list.length - 1)];
    if (t) t.focus({ preventScroll: true });
  },
  roving() {
    $('phone').querySelectorAll('[role=tablist],[role=radiogroup]').forEach((g) => {
      const items = Array.from(g.querySelectorAll('[role=tab],[role=radio]'));
      const on = items.find((b) => b.getAttribute('aria-selected') === 'true' || b.getAttribute('aria-checked') === 'true') || items[0];
      items.forEach((b) => b.setAttribute('tabindex', b === on ? '0' : '-1'));
    });
  },
  announce(fresh) {
    const now = new Set(Array.from($('phone').querySelectorAll('[data-live]')).map((e) => e.textContent.trim()).filter(Boolean));
    const fresh_ = Array.from(now).filter((t) => !this.live.has(t));
    this.live = now;
    if (fresh || !fresh_.length) return;
    const region = $('sr-live');
    region.textContent = '';
    setTimeout(() => { region.textContent = fresh_.join('。'); }, 60);
  }
};
document.addEventListener('click', (e) => {
  const a = e.target.closest('a[href$=".dc.html"]');
  if (a) { e.preventDefault(); App.go(a.getAttribute('href').replace(/^.*\//, '').replace('.dc.html', ''), true); return; }
  const b = e.target.closest('[data-go]');
  if (b) App.go(b.dataset.go);
});
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape') {
    const c = $('phone').querySelector('[data-close]');
    if (c) { e.preventDefault(); c.click(); }
    return;
  }
  const g = e.target.closest && e.target.closest('[role=tablist],[role=radiogroup]');
  if (!g || ['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', 'Home', 'End'].indexOf(e.key) < 0) return;
  const items = Array.from(g.querySelectorAll('[role=tab],[role=radio]'));
  let i = items.indexOf(e.target);
  if (i < 0) return;
  if (e.key === 'Home') i = 0;
  else if (e.key === 'End') i = items.length - 1;
  else i = (i + (e.key === 'ArrowLeft' || e.key === 'ArrowUp' ? -1 : 1) + items.length) % items.length;
  e.preventDefault();
  items[i].focus();
  items[i].click();
});
window.addEventListener('hashchange', () => { const n = location.hash.slice(1); if (n && n !== App.cur) App.go(n); });
window.addEventListener('DOMContentLoaded', () => App.go(location.hash.slice(1) || 'Login'));
"""

PAGE = """<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>鲜厨管家小程序原型</title>
<style>
/* 不从网络加载字体：本机装了 Noto Sans SC 就用它，否则退回苹方或微软雅黑，离线打开也一样 */
html,body{{margin:0;background:#E9ECE7;font-family:'Noto Sans SC','PingFang SC','Microsoft YaHei',sans-serif;color:#1E2A24}}
.wrap{{display:flex;flex-wrap:wrap;gap:32px;justify-content:center;align-items:flex-start;padding:32px 16px}}
.side{{flex:0 1 240px;display:flex;flex-direction:column;gap:16px}}
.side nav{{display:flex;flex-direction:column;gap:6px}}
.side h1{{font-size:20px;margin:0 0 4px}}
.side p{{font-size:13px;color:#55615A;margin:0 0 12px;line-height:1.6}}
.side h2{{font-size:12px;color:#55615A;margin:12px 0 2px;font-weight:700}}
.side button{{font:inherit;font-size:14px;text-align:left;padding:8px 12px;min-height:40px;border-radius:10px;border:1px solid #CDD3CB;background:#fff;color:#1E2A24;cursor:pointer}}
.side button[aria-current=page]{{background:#1F6B45;border-color:#1F6B45;color:#fff;font-weight:700}}
.demo{{border:1px dashed #9AA59D;border-radius:12px;padding:10px 12px 12px;display:flex;flex-direction:column;gap:8px}}
.demo[hidden]{{display:none}}
.demo h2{{margin:0}}
#demo{{display:flex;flex-direction:column;gap:6px}}
.sr-only{{position:absolute;width:1px;height:1px;padding:0;margin:-1px;overflow:hidden;clip:rect(0,0,0,0);white-space:nowrap;border:0}}
.device{{padding:12px;border-radius:44px;background:#1E2A24;box-shadow:0 18px 40px rgba(0,0,0,.18)}}
#phone{{width:375px;height:812px;border-radius:32px;overflow:hidden;background:#F3F5F2;position:relative}}
body.shot .side{{display:none}}
body.shot .wrap{{padding:0}}
body.shot .device{{padding:0;border-radius:0;box-shadow:none;background:none}}
body.shot #phone{{border-radius:0}}
</style>
</head>
<body>
<div class="wrap">
  <div class="side">
    <nav aria-label="页面列表">
      <h1>鲜厨管家小程序原型</h1>
      <p>375×812，示例数据，无后端。页面里的按钮和底部 TabBar 都能点击跳转；也可以在这里直接切换页面。</p>
{nav}
    </nav>
    <section id="demo-box" class="demo" aria-label="本页演示操作" hidden>
      <h2>本页演示操作（不属于界面）</h2>
      <div id="demo"></div>
    </section>
  </div>
  <div class="device"><div id="phone"></div></div>
</div>
<div id="sr-live" class="sr-only" role="status" aria-live="polite"></div>
{templates}
<script>{runtime}</script>
{scripts}
</body>
</html>
"""


def extract(name):
    text = (SRC / f"{name}.dc.html").read_text(encoding="utf-8")
    xdc = re.search(r"<x-dc>(.*?)</x-dc>", text, re.S).group(1)
    helmet = re.search(r"<helmet>(.*?)</helmet>", xdc, re.S)
    styles = "".join(re.findall(r"<style>.*?</style>", helmet.group(1), re.S)) if helmet else ""
    body = xdc.replace(helmet.group(0), "") if helmet else xdc
    script = re.search(r'<script type="text/x-dc"[^>]*>(.*?)</script>', text, re.S).group(1)
    if "</script" in script:
        sys.exit(f"{name}: script contains </script")
    return styles, body.strip(), script


def build_html():
    nav, templates, scripts, group = [], [], [], None
    for name, label, grp, _ in SCREENS:
        if grp != group:
            nav.append(f"    <h2>{grp}</h2>")
            group = grp
        nav.append(f'    <button type="button" data-go="{name}">{label}</button>')
        styles, body, script = extract(name)
        templates.append(f'<template id="tpl-{name}">{styles}\n{body}\n</template>')
        scripts.append(f"<script>SCREENS[{json.dumps(name)}] = (function () {{\n{script}\nreturn Component;\n}})();</script>")
    html = PAGE.format(nav="\n".join(nav), templates="\n".join(templates), runtime=RUNTIME, scripts="\n".join(scripts))
    OUT.write_text(html, encoding="utf-8", newline="\n")
    print(f"网页：{OUT.relative_to(HERE.parent)}（{len(html) // 1024} KB）")


def build_png(scale):
    from playwright.sync_api import sync_playwright
    PNG_DIR.mkdir(parents=True, exist_ok=True)
    errors = []
    with sync_playwright() as p:
        browser = p.chromium.launch(args=["--lang=zh-CN"])  # 日期控件按中文格式显示
        page = browser.new_page(viewport={"width": 375, "height": 812}, device_scale_factor=scale, locale="zh-CN")
        page.on("pageerror", lambda e: errors.append(str(e)))
        for name, label, _, png in SCREENS:
            page.goto(OUT.as_uri() + "#" + name)
            page.wait_for_load_state("networkidle")
            page.evaluate("document.body.classList.add('shot')")
            page.evaluate("document.fonts.ready")
            page.wait_for_timeout(200)
            page.locator("#phone").screenshot(path=str(PNG_DIR / f"{png}.png"))
            print(f"PNG：figures/ui/{png}.png  {label}")
        browser.close()
    if errors:
        sys.exit("页面脚本报错：\n" + "\n".join(errors))


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--png", action="store_true", help="同时导出每页 PNG")
    ap.add_argument("--scale", type=int, default=2, help="PNG 像素倍数，默认 2（750×1624）")
    a = ap.parse_args()
    build_html()
    if a.png:
        build_png(a.scale)
