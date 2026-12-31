"""Render the three ER diagrams from plantuml/er_*.puml in a three-column print layout."""
from pathlib import Path
import re
import shutil
import subprocess
import tempfile

BASE = Path(__file__).resolve().parents[1]
SRC_DIR = BASE / "figures" / "er_src"
OUT_DIR = BASE / "figures"


def label(x, y, value, size=24, anchor="middle", style=""):
    return (f'<text x="{x}" y="{y}" font-size="{size}" text-anchor="{anchor}" '
            f'style="{style}" dominant-baseline="central">{value}</text>')


def entity(x, y, w, h, name, fields):
    left, top = x - w // 2, y - h // 2
    box = f'<rect x="{left}" y="{top}" width="{w}" height="{h}"/>'
    if not fields:
        return box + label(x, y, name, 29, style="font-weight:bold")
    parts = [box, label(x, top + 22, name, 26, style="font-weight:bold"),
             f'<path d="M {left} {top+44} h {w} M {left+54} {top+44} v {h-44}"/>']
    for i, field in enumerate(fields):
        key = "PK" if field.startswith("* ") else "FK" if field.endswith(" (FK)") else ""
        field = field.removeprefix("* ").removesuffix(" (FK)")
        cy = top + 64 + 34 * i
        if key:
            parts.append(label(left + 27, cy, key, 21, style="font-weight:bold"))
        parts.append(label(left + 66, cy, field, 24, "start",
                           "text-decoration:underline" if key == "PK" else ""))
    return "\n".join(parts)


def relation(a, b, start, end, verb):
    x, y, w, h = a
    u, v, _, k = b
    if y > v or (y == v and x > u):
        return relation(b, a, end, start, verb)
    if y == v:
        x, u = x + w // 2, u - w // 2
        marks = label(x + 6, y - 19, start, 22, "start") + label(u - 6, v - 19, end, 22, "end")
    else:
        y, v = y + h // 2, v - k // 2
        if x == u:
            marks = label(x + 10, y + 20, start, 22, "start") + label(u + 10, v - 20, end, 22, "start")
        else:
            sign = 1 if x < u else -1
            x, u = x + sign * (w // 2 - 23), u - sign * (w // 2 - 23)
            marks = label(x - sign * 19, y + 20, start, 22) + label(u + sign * 19, v - 20, end, 22)
    line = f'<path d="M {x} {y} L {u} {v}"/>'
    if verb:
        cx, cy = (x + u) // 2, (y + v) // 2
        line += f'<path d="M {cx-57} {cy} l 57 -34 57 34 -57 34 Z"/>'
        line += label(cx, cy, verb, 23)
    return line + marks


def render(name):
    source = (BASE / "plantuml" / f"{name}.puml").read_text(encoding="utf-8")
    overview = name == "er_overview"
    if overview:
        nodes = [(key, title, []) for title, key in re.findall(r'entity "(.+)" as (\w+)', source)]
        width, gap, row_gap = 216, 226, 122
    else:
        nodes = [(key, key, body.splitlines()) for key, body in
                 re.findall(r"entity (\w+) \{\n(.*?)\n\}|' empty", source, re.S)]
        width, gap, row_gap = 316, 126, 98

    boxes, parts = {}, []
    y = 8
    for i in range(0, len(nodes), 3):
        row = nodes[i:i+3]
        heights = [68 if overview else 50 + 34 * len(fields) for _, _, fields in row]
        center = y + max(heights) // 2
        for col, ((key, title, fields), height) in enumerate(zip(row, heights)):
            if key:
                x = 8 + width // 2 + col * (width + gap)
                boxes[key] = x, center, width, height
                parts.append(entity(*boxes[key], title, [f.strip() for f in fields]))
        y += max(heights) + row_gap
    for a, start, end, b, verb in re.findall(r'(\w+) "(.+?)" -- "(.+?)" (\w+)(?: : (.+))?', source):
        parts.append(relation(boxes[a], boxes[b], start, end, verb))
    w, h = 3 * width + 2 * gap + 16, y - row_gap + 8
    diagram = "\n".join(parts)
    html = f"""<!doctype html>
<html lang="zh-CN"><meta charset="utf-8">
<style>
body{{margin:0;background:white;overflow:hidden}}
svg{{display:block;font-family:Arial,"Microsoft YaHei",sans-serif}}
path,rect{{stroke:#161616;stroke-width:2.3;fill:white}}
text{{fill:#111}}
</style>
<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">
{diagram}
</svg></html>"""
    return html, w, h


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
    browser = find_browser()
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as profile:
        for name in ("er_overview", "er_part1_core", "er_part2_analysis_infra"):
            html, w, h = render(name)
            html_path = SRC_DIR / f"{name}.html"
            png_path = OUT_DIR / f"{name}.png"
            html_path.write_text(html, encoding="utf-8")
            subprocess.run([
                browser, "--headless=new", "--disable-gpu", "--hide-scrollbars",
                f"--user-data-dir={profile}", f"--window-size={w},{h}",
                "--force-device-scale-factor=3", f"--screenshot={png_path}",
                html_path.as_uri(),
            ], check=True)


if __name__ == "__main__":
    main()
