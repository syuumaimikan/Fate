"""Builds review contact sheets from the autotest screenshots (run/screenshots/gwtest).

Run: python tools/contact_sheet.py [filter]
Writes run/screenshots/gwtest_sheets/<group>_<n>.png, one row per action (frames left to right).
"""
import os
import re
import sys
from collections import OrderedDict

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "run", "screenshots")
SRC = os.path.join(ROOT, "gwtest")
OUT = os.path.join(ROOT, "gwtest_sheets")
TW, TH = 384, 216
COLS = 6
ROWS_PER_SHEET = 7
LABEL = 18


def main(flt=""):
    os.makedirs(OUT, exist_ok=True)
    files = sorted(f for f in os.listdir(SRC) if f.endswith(".png") and flt in f)
    groups = OrderedDict()
    for f in files:
        m = re.match(r"(\d\d_[a-z_]+?)_(\d\d)_(.+)\.png$", f)
        if not m:
            continue
        g, seq, rest = m.groups()
        # frames of one action share the row key "<seq>_<action>"; stills are their own rows
        fm = re.match(r"(.+)_(\d+)_t(\d+)$", rest)
        row = f"{seq}_{fm.group(1)}" if fm else f"{seq}_{rest.rsplit('_', 1)[0] if rest.endswith(('_a', '_b')) else rest}"
        groups.setdefault(g, OrderedDict()).setdefault(row, []).append((f, fm.group(3) if fm else rest))
    made = []
    for g, rows in groups.items():
        # pack still rows (single images) together so the sheet is dense
        packed, stills = [], []
        for name, frames in rows.items():
            if len(frames) == 1 or name.split("_", 1)[1] in ("idle34", "front", "back", "side"):
                stills.extend((f"{name}", fr) for fr in frames)
            else:
                frames = sorted(frames, key=lambda fr: int(fr[1]) if fr[1].isdigit() else 0)
                for i in range(0, len(frames), COLS):
                    packed.append((name, frames[i:i + COLS]))
        still_rows = [(" / ".join(s[0].split("_", 1)[1] for s in stills[i:i + COLS]), [s[1] for s in stills[i:i + COLS]])
                      for i in range(0, len(stills), COLS)]
        all_rows = still_rows + packed
        for si in range(0, len(all_rows), ROWS_PER_SHEET):
            chunk = all_rows[si:si + ROWS_PER_SHEET]
            sheet = Image.new("RGB", (COLS * TW, len(chunk) * (TH + LABEL)), (16, 16, 20))
            d = ImageDraw.Draw(sheet)
            for r, (name, frames) in enumerate(chunk):
                y = r * (TH + LABEL)
                for c, (f, lab) in enumerate(frames[:COLS]):
                    im = Image.open(os.path.join(SRC, f)).convert("RGB").resize((TW, TH), Image.LANCZOS)
                    sheet.paste(im, (c * TW, y + LABEL))
                    d.text((c * TW + 4, y + 3), f"{name}  t{lab}" if lab.isdigit() else lab, fill=(255, 230, 120))
            path = os.path.join(OUT, f"{g}_{si // ROWS_PER_SHEET}.png")
            sheet.save(path)
            made.append(path)
    print("\n".join(made))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "")
