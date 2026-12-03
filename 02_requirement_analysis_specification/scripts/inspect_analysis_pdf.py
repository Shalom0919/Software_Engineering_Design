# -*- coding: utf-8 -*-
import re
from pathlib import Path
import pymupdf

BASE = Path(__file__).resolve().parent.parent
PDF = BASE / "鲜厨管家需求分析规约.pdf"
LOG = BASE / "鲜厨管家需求分析规约.log"
OUT = BASE / ".preview_pages"
OUT.mkdir(parents=True, exist_ok=True)

if LOG.exists():
    log_txt = LOG.read_text(encoding="utf-8", errors="ignore")
    errs = [l for l in log_txt.splitlines() if l.startswith("! ") or "Missing character" in l or "LaTeX Warning: Reference" in l]
    overfulls = re.findall(r"Overfull \\hbox \(([0-9.]+)pt too wide\).*?(?:lines? [0-9-]+)", log_txt)
    big_overfull = [m for m in re.finditer(r"Overfull \\hbox \(([0-9.]+)pt too wide\).*", log_txt) if float(m.group(1)) > 5.0]
    print(f"Errors / Missing chars / Undef refs: {len(errs)}")
    for e in errs[:20]:
        print("  ", e)
    print(f"Overfull > 5pt: {len(big_overfull)}")
    for m in big_overfull[:20]:
        print("  ", m.group(0))

doc = pymupdf.open(str(PDF))
print(f"\nTotal PDF pages: {len(doc)}")
toc = doc.get_toc()
print(f"PDF Bookmarks ({len(toc)}):")
for lvl, title, pg in toc:
    print(f"  {'  '*(lvl-1)}{title} (p.{pg})")

print("\nPage content summary (checking for sparse/orphan pages):")
sparse = []
for i, pg in enumerate(doc):
    txt = pg.get_text().strip()
    lines = [l for l in txt.splitlines() if l.strip()]
    imgs = pg.get_images()
    # Subtract header & footer lines (~2)
    body_lines = max(0, len(lines) - 2)
    flag = ""
    if len(imgs) == 0 and body_lines <= 6:
        flag = " <-- SPARSE!"
        sparse.append(i + 1)
    elif len(imgs) == 0 and body_lines <= 12:
        flag = " (light)"
    print(f"  P{i+1:02d}: {len(imgs)} imgs, {body_lines:2d} body lines{flag}")

# Render key pages + any sparse pages
sample_pages = sorted(set([1, 2, 4, 5, 6, 8, 9, 12, 16, 17, 19, 20, 22, 23, 25, 27, 30, len(doc)-2, len(doc)-1, len(doc)] + sparse))
for pno in sample_pages:
    if 1 <= pno <= len(doc):
        pix = doc[pno - 1].get_pixmap(dpi=130)
        pix.save(str(OUT / f"page_{pno:02d}.png"))
print(f"\nRendered {len(sample_pages)} preview PNGs to {OUT}")
