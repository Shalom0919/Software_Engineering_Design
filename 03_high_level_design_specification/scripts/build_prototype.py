"""把 prototype/{styles,core,screens,assets/images} 打包成完全离线的单文件原型网页，并可导出 15 张 375×812 高清 PNG。

用法（在仓库根目录）：
    python 03_high_level_design_specification/scripts/build_prototype.py          # 只生成网页
    python 03_high_level_design_specification/scripts/build_prototype.py --png    # 同时导出 figures/ui/*.png（需 Playwright Chromium）
"""
import argparse
import base64
import json
import pathlib
import shutil
import subprocess
import sys

HERE = pathlib.Path(__file__).resolve().parents[1]
PROTO = HERE / "prototype"
OUT = PROTO / "鲜厨管家小程序原型.html"
IMG_DIR = PROTO / "assets" / "images"
PNG_DIR = HERE / "figures" / "ui"

STYLES = [
    "styles/tokens.css",
    "styles/base.css",
    "styles/components.css",
    "styles/showcase.css",
]

CORE = [
    "core/icons.js",
    "core/artwork.js",
    "core/store.js",
    "core/app.js",
]

# (文件名, 页面名, PNG 文件名)
SCREENS = [
    ("Login", "登录", "mp01_login"),
    ("Main", "冰箱首页", "mp02_fridge"),
    ("AddItem", "手动入库", "mp03_add_item"),
    ("PreEntry", "预录入复核", "mp04_pre_entry"),
    ("Tonight", "今晚吃什么", "mp05_tonight"),
    ("Recipe", "菜谱详情", "mp06_recipe"),
    ("AiChef", "AI 配菜", "mp07_ai_chef"),
    ("Shopping", "采购清单", "mp08_shopping"),
    ("Discover", "发现", "mp09_discover"),
    ("Me", "我的", "mp10_me"),
    ("Report", "月度报告", "mp11_report"),
    ("Preferences", "偏好设置", "mp12_preferences"),
    ("Security", "账号安全", "mp13_security"),
    ("Favorites", "收藏与AI历史", "mp14_favorites"),
    ("Publish", "发布菜谱", "mp15_publish"),
]

HTML_SHELL = """<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>鲜厨管家小程序原型</title>
<style>
{styles}
</style>
</head>
<body>
<a class="skip-link" href="#main">跳到主要内容</a>
<div class="studio">
  <aside class="studio-side" aria-label="原型导航与控制">
    <div class="studio-brand">
      <h1>鲜厨管家原型</h1>
      <p>375×812 离线可交互原型（Pure Airy Kitchen）。内嵌高清食材与菜品摄影，页面交互与数据实时联动。</p>
    </div>

    <div class="studio-controls">
      <button type="button" id="theme-toggle-btn" class="studio-ctrl-btn" aria-pressed="false" data-action="toggleTheme">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M19.5 14.5A7.5 7.5 0 0 1 9.5 4.5a7.5 7.5 0 1 0 10 10Z"/></svg>
        <span>深色模式</span>
      </button>
      <button type="button" class="studio-ctrl-btn" data-action="resetStore">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 12a7.5 7.5 0 0 1 13-5.2L19.5 9M19.5 4.5V9H15M19.5 12a7.5 7.5 0 0 1-13 5.2L4.5 15M4.5 19.5V15H9"/></svg>
        <span>重置数据</span>
      </button>
    </div>

    <nav id="studio-nav" class="studio-nav" aria-label="页面目录"></nav>

    <section id="demo-box" class="studio-demo" aria-label="本页演示触发器" hidden>
      <h2>演示边界场景（非界面内容）</h2>
      <div id="demo-list" class="studio-demo-list"></div>
    </section>
  </aside>

  <div class="device-stage">
    <div class="device-bezel">
      <div id="phone" role="application" aria-label="鲜厨管家微信小程序视图">
        <div id="phone-topbar"></div>
        <div id="phone-view"></div>
        <div id="phone-tabbar"></div>
        <div id="phone-undo"></div>
        <div id="phone-overlay"></div>
        <div id="phone-toast"></div>
      </div>
    </div>
  </div>
</div>

<div id="sr-live" class="sr-only" role="status" aria-live="polite"></div>

<script>
{scripts}
</script>
</body>
</html>
"""


def read_photos_js():
    photos = {}
    if IMG_DIR.exists():
        for img_path in sorted(IMG_DIR.glob("*.jpg")):
            b64 = base64.b64encode(img_path.read_bytes()).decode("ascii")
            photos[img_path.stem] = "data:image/jpeg;base64," + b64
    return "window.FC = window.FC || {};\nwindow.FC.Photos = " + json.dumps(photos, ensure_ascii=True) + ";"


def read_bundle_parts():
    css_chunks = []
    for rel in STYLES:
        p = PROTO / rel
        css_chunks.append(f"/* --- {rel} --- */\n" + p.read_text(encoding="utf-8"))

    js_chunks = [read_photos_js()]
    for rel in CORE + [f"screens/{name}.js" for name, _, _ in SCREENS]:
        p = PROTO / rel
        text = p.read_text(encoding="utf-8")
        if "</script" in text.lower():
            sys.exit(f"ERROR: {rel} contains </script sequence")
        js_chunks.append(f"// --- {rel} ---\n" + text)

    return "\n\n".join(css_chunks), "\n\n".join(js_chunks)


def build_html():
    styles, scripts = read_bundle_parts()
    html = HTML_SHELL.format(styles=styles, scripts=scripts)
    OUT.write_text(html, encoding="utf-8", newline="\n")
    print(f"网页：{OUT.relative_to(HERE.parent)}（{len(html) // 1024} KB）")


def _find_chromium():
    candidates = [
        shutil.which("chrome"),
        shutil.which("google-chrome"),
        shutil.which("msedge"),
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    ]
    for c in candidates:
        if c and pathlib.Path(c).exists():
            return str(c)
    return None


def _build_png_chrome(scale, theme):
    exe = _find_chromium()
    if not exe:
        sys.exit("未安装 playwright 且未找到本机 Chrome/Edge，无法导出 PNG。")
    PNG_DIR.mkdir(parents=True, exist_ok=True)
    for name, label, png in SCREENS:
        out_png = PNG_DIR / f"{png}.png"
        url = f"{OUT.as_uri()}?shot=1&theme={theme}#{name}"
        cmd = [
            exe,
            "--headless=new",
            "--disable-gpu",
            "--hide-scrollbars",
            "--lang=zh-CN",
            "--window-size=375,812",
            f"--force-device-scale-factor={scale}",
            "--virtual-time-budget=1200",
            f"--screenshot={out_png}",
            url,
        ]
        res = subprocess.run(cmd, capture_output=True, text=True)
        if res.returncode != 0 or not out_png.exists():
            sys.exit(f"导出 {png}.png 失败：{res.stderr or res.stdout}")
        print(f"PNG：figures/ui/{png}.png  {label}")


def build_png(scale, theme):
    try:
        from playwright.sync_api import sync_playwright
    except ModuleNotFoundError:
        _build_png_chrome(scale, theme)
        return

    PNG_DIR.mkdir(parents=True, exist_ok=True)
    errors = []
    with sync_playwright() as p:
        browser = p.chromium.launch(args=["--lang=zh-CN"])
        page = browser.new_page(
            viewport={"width": 375, "height": 812},
            device_scale_factor=scale,
            locale="zh-CN",
        )
        page.on("pageerror", lambda e: errors.append(f"pageerror: {e}"))
        page.on("console", lambda m: errors.append(f"console.{m.type}: {m.text}") if m.type == "error" else None)

        for name, label, png in SCREENS:
            page.goto(OUT.as_uri() + "#" + name)
            page.wait_for_load_state("networkidle")
            if theme == "dark":
                page.evaluate("window.FC.App.setTheme('dark')")
            page.evaluate("document.body.classList.add('shot')")
            page.evaluate("document.fonts.ready")
            page.evaluate("Promise.all(Array.from(document.images).map(i => i.complete ? Promise.resolve() : new Promise(r => { i.onload = i.onerror = r; })))")
            page.wait_for_timeout(120)
            page.locator("#phone").screenshot(path=str(PNG_DIR / f"{png}.png"))
            print(f"PNG：figures/ui/{png}.png  {label}")

        browser.close()

    if errors:
        sys.exit("页面脚本报错：\n" + "\n".join(errors))


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--png", action="store_true", help="同时导出每页 PNG")
    ap.add_argument("--scale", type=int, default=2, help="PNG 像素倍数，默认 2（750×1624）")
    ap.add_argument("--theme", choices=["light", "dark"], default="light", help="PNG 导出主题，默认 light")
    args = ap.parse_args()
    build_html()
    if args.png:
        build_png(args.scale, args.theme)
