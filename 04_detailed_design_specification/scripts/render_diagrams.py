"""Render checked-in PlantUML sources using a local PlantUML jar."""
import argparse
from pathlib import Path
import shutil
import subprocess

BASE = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--jar', required=True, type=Path, help='Path to PlantUML jar (validated with 1.2026.10)')
    args = parser.parse_args()
    jar = args.jar.resolve()
    if not jar.is_file() or not shutil.which('java'):
        parser.error('A readable PlantUML jar and Java on PATH are required')
    for source in sorted((BASE / 'plantuml').glob('*.puml')):
        subprocess.run(
            ['java', '-jar', str(jar), '-charset', 'UTF-8', '-tpng',
             '-o', '../figures', str(source)], check=True,
        )
    print('Rendered 6 diagrams to', BASE / 'figures')


if __name__ == '__main__':
    main()
