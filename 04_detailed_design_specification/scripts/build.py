"""Build the design document from any working directory with three XeLaTeX passes."""
from pathlib import Path
import re
import shutil
import subprocess

BASE = Path(__file__).resolve().parents[1]
NAME = "鲜厨管家详细设计规约"


def main():
    engine = shutil.which("xelatex")
    if not engine:
        raise SystemExit("XeLaTeX not found. Install TeX Live with ctex and add xelatex to PATH.")
    output = BASE / ".build"
    output.mkdir(exist_ok=True)
    for run in range(1, 4):
        result = subprocess.run(
            [engine, "-interaction=nonstopmode", "-halt-on-error", "-file-line-error",
             "-output-directory=.build", f"{NAME}.tex"],
            cwd=BASE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        )
        (output / f"pass-{run}.txt").write_bytes(result.stdout)
        print(f"XeLaTeX pass {run}/3: exit {result.returncode}", flush=True)
        if result.returncode:
            print(result.stdout.decode("utf-8", errors="replace")[-6000:])
            raise SystemExit(result.returncode)
    log = (output / f"{NAME}.log").read_text("utf-8", errors="replace")
    problems = [line for line in log.splitlines() if re.search(
        r"Missing character:|undefined|multiply defined|Overfull \\[hv]box|Rerun to get|Label\(s\) may have changed", line
    )]
    if problems:
        print("Final-pass checks failed:\n" + "\n".join(problems))
        raise SystemExit(1)
    shutil.copy2(output / f"{NAME}.pdf", BASE / f"{NAME}.pdf")
    print(f"Verified PDF: {BASE / (NAME + '.pdf')}")


if __name__ == "__main__":
    main()
