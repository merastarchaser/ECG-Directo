#!/usr/bin/env python3
"""Validate repository-relative Markdown links and documentation screenshots."""
from pathlib import Path
from urllib.parse import unquote
import re
import struct
import sys

root = Path(__file__).resolve().parents[1]
failures = []
for file in [root / 'README.md', root / 'CONTRIBUTING.md', *sorted((root / 'docs').glob('*.md'))]:
    text = file.read_text(encoding='utf-8')
    links = re.findall(r'\]\(([^)]+)\)', text) + re.findall(r'<img\s+[^>]*src="([^"]+)"', text)
    for link in links:
        target = link.split('#', 1)[0]
        if not target or re.match(r'^[a-zA-Z]+:', target):
            continue
        if not (file.parent / unquote(target)).is_file():
            failures.append(f'{file.relative_to(root)} references missing file {target}')
images = sorted((root / 'docs' / 'screenshots').glob('*.png'))
if len(images) < 10:
    failures.append('Expected screenshots covering watch and phone flows')
for file in images:
    data = file.read_bytes()
    if data[:8] != b'\x89PNG\r\n\x1a\n' or len(data) < 24:
        failures.append(f'Invalid PNG {file.name}')
        continue
    width, height = struct.unpack('>II', data[16:24])
    if min(width, height) < 300:
        failures.append(f'Screenshot too small {file.name}')
if failures:
    print('\n'.join(failures), file=sys.stderr)
    sys.exit(1)
print(f'Documentation links and {len(images)} screenshots verified.')
