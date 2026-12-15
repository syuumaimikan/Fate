"""Draws the icons of the skill wheels: one per craft of magecraft, one per Servant technique.

Every icon is a glyph built from a few strokes, lit from above and tinted with the colour of the
craft or of the Servant. Run from the project root:  python tools/gen_icons.py [--sheet out.png]
"""
import json
import math
import os
import re
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

OUT = 'src/main/resources/assets/grailwar/textures/gui'
S = 8          # supersampling
N = 64         # finished size
PI = math.pi


class Glyph:
    """A 64x64 canvas drawn oversized: a body, and a darker inlay cut into it."""

    def __init__(self):
        self.body = Image.new('L', (N * S, N * S), 0)
        self.inlay = Image.new('L', (N * S, N * S), 0)

    def _d(self, cut):
        return ImageDraw.Draw(self.inlay if cut == 'inlay' else self.body), 0 if cut is True else 255

    def poly(self, pts, cut=False):
        d, c = self._d(cut)
        d.polygon([(x * S, y * S) for x, y in pts], fill=c)
        return self

    def disc(self, x, y, r, cut=False, ry=None):
        d, c = self._d(cut)
        ry = r if ry is None else ry
        d.ellipse([(x - r) * S, (y - ry) * S, (x + r) * S, (y + ry) * S], fill=c)
        return self

    def line(self, pts, w, cut=False):
        d, c = self._d(cut)
        p = [(x * S, y * S) for x, y in pts]
        d.line(p, fill=c, width=int(w * S), joint='curve')
        for x, y in (p[0], p[-1]):
            d.ellipse([x - w * S / 2, y - w * S / 2, x + w * S / 2, y + w * S / 2], fill=c)
        return self

    def ring(self, x, y, r, w, cut=False):
        return self.arc(x, y, r, 0, 360, w, cut)

    def arc(self, x, y, r, a0, a1, w, cut=False, ry=None):
        ry = r if ry is None else ry
        n = max(6, int(abs(a1 - a0) / 4))
        return self.line([(x + math.cos(math.radians(a0 + (a1 - a0) * i / n)) * r,
                           y + math.sin(math.radians(a0 + (a1 - a0) * i / n)) * ry) for i in range(n + 1)], w, cut)

    def curve(self, p0, p1, p2, p3, w0, w1, cut=False):
        """A Bezier stroke whose width runs from w0 to w1."""
        d, c = self._d(cut)
        for i in range(161):
            t = i / 160
            u = 1 - t
            x = u ** 3 * p0[0] + 3 * u * u * t * p1[0] + 3 * u * t * t * p2[0] + t ** 3 * p3[0]
            y = u ** 3 * p0[1] + 3 * u * u * t * p1[1] + 3 * u * t * t * p2[1] + t ** 3 * p3[1]
            r = (w0 + (w1 - w0) * t) / 2
            d.ellipse([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], fill=c)
        return self

    def star(self, x, y, r, inner, points=4, turn=-90.0, cut=False):
        pts = []
        for i in range(points * 2):
            a = math.radians(turn + 180 / points * i)
            q = r if i % 2 == 0 else inner
            pts.append((x + math.cos(a) * q, y + math.sin(a) * q))
        return self.poly(pts, cut)

    def crescent(self, x, y, r, a0, a1, thick, cut=False):
        """A sword stroke: a sickle that swells in the middle and tapers to both ends."""
        n = 48
        out, back = [], []
        for i in range(n + 1):
            t = i / n
            a = math.radians(a0 + (a1 - a0) * t)
            q = thick * math.sin(PI * t) ** 0.8
            out.append((x + math.cos(a) * r, y + math.sin(a) * r))
            back.append((x + math.cos(a) * (r - q), y + math.sin(a) * (r - q)))
        return self.poly(out + back[::-1], cut)

    def blade(self, x0, y0, x1, y1, w, guard=True, grip=9.0, cut=False):
        """A sword from pommel to point."""
        dx, dy = x1 - x0, y1 - y0
        n = math.hypot(dx, dy)
        dx, dy = dx / n, dy / n
        px, py = -dy, dx
        gx, gy = x0 + dx * grip, y0 + dy * grip
        tip = min(w * 1.9, (n - grip) * 0.4)
        bx, by = x1 - dx * tip, y1 - dy * tip
        h = w / 2
        self.poly([(gx + px * h, gy + py * h), (bx + px * h, by + py * h), (x1, y1), (bx - px * h, by - py * h), (gx - px * h, gy - py * h)], cut)
        self.line([(gx + dx * 3, gy + dy * 3), (bx, by)], max(0.8, w * 0.16), 'inlay')
        if guard:
            g = w * 1.35
            self.line([(gx + px * g, gy + py * g), (gx - px * g, gy - py * g)], max(2.2, w * 0.42), cut)
            self.line([(x0, y0), (gx, gy)], max(2.0, w * 0.45), cut)
            self.disc(x0, y0, max(1.6, w * 0.36), cut)
        return self

    def eye(self, x, y, w, h, iris):
        up = [(x - w + 2 * w * i / 24, y - h * math.sin(PI * i / 24)) for i in range(25)]
        dn = [(x + w - 2 * w * i / 24, y + h * math.sin(PI * i / 24)) for i in range(25)]
        self.line(up + dn + up[:1], 3.0)
        self.disc(x, y, iris)
        self.disc(x, y, iris * 0.42, True)
        return self

    def finish(self, tint):
        body = self.body
        glow = body.filter(ImageFilter.GaussianBlur(3.2 * S)).point(lambda v: min(255, int(v * 1.1)))
        edge = body.filter(ImageFilter.MaxFilter(2 * (S * 2 // 2) + 1))
        size = (N * S, N * S)
        dark = tuple(int(c * 0.14) for c in tint)
        hot = tuple(int(255 - (255 - c) * 0.22) for c in tint)
        low = tuple(int(c * 0.84) for c in tint)
        out = Image.new('RGBA', size, tint + (0,))
        out.putalpha(glow.point(lambda v: int(v * 0.55)))
        out = Image.alpha_composite(out, _flat(size, dark, edge.point(lambda v: int(v * 0.92))))
        grad = Image.new('RGB', (1, N * S))
        for y in range(N * S):
            t = max(0.0, min(1.0, (y / S - 8) / 48))
            grad.putpixel((0, y), tuple(int(hot[i] + (low[i] - hot[i]) * t) for i in range(3)))
        lit = grad.resize(size).convert('RGBA')
        lit.putalpha(body)
        out = Image.alpha_composite(out, lit)
        # a bright rim along the upper edges, as if the glyph were struck in relief
        rim = ImageChops.subtract(body, ImageChops.offset(body, 0, int(1.1 * S)))
        out = Image.alpha_composite(out, _flat(size, (255, 255, 255), rim.point(lambda v: int(v * 0.75))))
        cut = ImageChops.multiply(self.inlay, body)
        out = Image.alpha_composite(out, _flat(size, dark, cut.point(lambda v: int(v * 0.72))))
        return out.resize((N, N), Image.LANCZOS)


def _flat(size, rgb, alpha):
    im = Image.new('RGBA', size, rgb + (0,))
    im.putalpha(alpha)
    return im


# ------------------------------------------------------------------------------------------ glyphs
def sword(g):
    g.blade(13, 51, 52, 12, 7)


def swords(g):
    g.blade(12, 52, 52, 12, 6).blade(52, 52, 12, 12, 6)


def wire_sword(g):
    """A blade half imagined: outline first, steel after."""
    g.blade(13, 51, 52, 12, 10)
    g.poly([(24, 42), (43, 21), (46, 24), (26, 44)], True)
    g.line([(9, 30), (17, 30), (22, 25)], 1.6).line([(34, 55), (34, 47), (39, 42)], 1.6)
    g.disc(8, 30, 2.2).disc(34, 56, 2.2)
    g.star(50, 46, 7, 1.8)


def circuit_sword(g):
    g.blade(32, 57, 32, 6, 9)
    for s in (-1, 1):
        g.line([(32 + s * 8, 22), (32 + s * 13, 22), (32 + s * 18, 16)], 2).disc(32 + s * 19, 15, 2.6)
        g.line([(32 + s * 8, 32), (32 + s * 20, 32)], 2).disc(32 + s * 22, 32, 2.6)
        g.line([(32 + s * 8, 41), (32 + s * 13, 41), (32 + s * 18, 47)], 2).disc(32 + s * 19, 48, 2.6)


def slash(g):
    g.crescent(20, 46, 38, -100, 10, 13)
    g.crescent(20, 46, 26, -88, -6, 5)


def cross_slash(g):
    g.crescent(6, 58, 48, -82, -8, 9).crescent(58, 58, 48, -98, -172, 9)


def many_slash(g):
    for i in range(8):
        a = math.radians(i * 45 + 22)
        x, y = 32 + math.cos(a) * 7, 32 + math.sin(a) * 7
        b = a + 0.55
        ex, ey = x + math.cos(b) * 22, y + math.sin(b) * 22
        px, py = -math.sin(b) * 2.7, math.cos(b) * 2.7
        mx, my = (x + ex) / 2, (y + ey) / 2
        g.poly([(x, y), (mx + px, my + py), (ex, ey), (mx - px, my - py)])
    g.disc(32, 32, 3)


def tri_slash(g):
    """Three cuts from three sides at once."""
    for turn in (-90, 30, 150):
        a = math.radians(turn)
        g.crescent(32 - math.cos(a) * 12, 32 - math.sin(a) * 12, 33, turn - 58, turn + 58, 8)


def iai(g):
    """The draw: one flat line of light and the sheath it left."""
    g.poly([(4, 33), (36, 28.5), (60, 31), (36, 34.5)])
    g.line([(10, 50), (34, 40)], 5).line([(13, 48.8), (31, 41.2)], 1.2, 'inlay')
    g.star(47, 31, 14, 2.6)


def spear(g):
    g.line([(8, 56), (42, 22)], 3.4)
    g.poly([(36, 20), (58, 6), (44, 28)]).line([(42, 22), (54, 10)], 1.0, 'inlay')
    g.line([(33, 23), (41, 31)], 3)


def barbed_spear(g):
    spear(g)
    for t in (0.36, 0.54, 0.72):
        x, y = 8 + 34 * t, 56 - 34 * t
        g.poly([(x - 1, y - 1), (x - 9, y - 7), (x + 3, y - 4)]).poly([(x + 1, y + 1), (x + 7, y + 9), (x + 4, y - 3)])


def two_spears(g):
    for s in (-1, 1):
        g.line([(32 - s * 22, 57), (32 + s * 14, 18)], 3)
        g.poly([(32 + s * 9, 17), (32 + s * 23, 5), (32 + s * 18, 24)])


def thrown_spear(g):
    g.line([(22, 44), (44, 20)], 3.2).poly([(39, 19), (58, 6), (47, 27)])
    for x, y, n in ((8, 46, 12), (14, 56, 12), (6, 58, 8)):
        g.line([(x, y), (x + n, y - n * 1.08)], 1.8)


def bow(g):
    g.arc(20, 32, 25, -72, 72, 4.2)
    g.line([(28, 8), (12, 32), (28, 56)], 1.2)
    g.line([(12, 32), (52, 32)], 2.4).poly([(50, 27), (60, 32), (50, 37)])


def arrow_rain(g):
    for x, y in ((16, 10), (32, 4), (48, 12), (24, 26), (42, 30)):
        g.line([(x, y), (x - 5, y + 20)], 2.2).poly([(x - 9, y + 18), (x - 6.5, y + 28), (x - 1, y + 20)])
        g.line([(x - 2.6, y - 1), (x + 0, y + 4), (x + 3, y)], 1.4)


def poison_arrow(g):
    g.line([(10, 54), (44, 20)], 2.8).poly([(38, 18), (58, 6), (46, 26)])
    g.line([(8, 48), (14, 50), (16, 56)], 2).line([(13, 43), (19, 45), (21, 51)], 2)
    drop(g, 45, 46, 8)
    drop(g, 29, 52, 4.5)


def drop(g, x=32, y=36, r=17, cut=False):
    g.disc(x, y, r, cut)
    g.poly([(x - r * 0.88, y - r * 0.46), (x, y - r * 1.9), (x + r * 0.88, y - r * 0.46)], cut)
    if cut is False:
        g.arc(x, y, r * 0.62, 100, 170, max(1, r * 0.14), 'inlay')


def blood(g):
    drop(g, 32, 38, 15)
    g.line([(12, 18), (22, 28)], 2.6).line([(52, 18), (42, 28)], 2.6)


def drops_in(g):
    """Life running in towards the palm."""
    g.disc(32, 32, 7)
    for i in range(6):
        a = i * PI / 3
        p = lambda r, t: (32 + math.cos(a + t) * r, 32 + math.sin(a + t) * r)
        g.curve(p(29, 0.75), p(24, 0.2), p(17, 0.0), p(11, 0.0), 5.5, 1.2)


def orb(g):
    g.disc(32, 32, 14)
    g.disc(27, 27, 3.4, 'inlay')
    g.ring(32, 32, 21, 1.6).star(32, 32, 30, 2.0, 4)
    g.disc(32, 32, 14)


def curse_orb(g):
    g.disc(41, 23, 13)
    g.arc(41, 23, 7, 120, 330, 2.0, 'inlay')
    g.poly([(31, 16), (47, 35), (5, 59)])
    g.poly([(28, 24), (36, 32), (12, 50)], 'inlay')


def great_orb(g):
    g.disc(38, 26, 18)
    g.arc(38, 26, 11, 100, 340, 2.4, 'inlay').disc(38, 26, 4, 'inlay')
    for x, y, n in ((4, 42, 14), (10, 56, 15), (24, 60, 10)):
        g.line([(x, y), (x + n, y - n * 0.75)], 2.6)


def burst(g):
    g.star(32, 32, 30, 10, 8, -90)
    g.disc(32, 32, 7, 'inlay')


def bullet(g):
    g.poly([(14, 40), (36, 18), (46, 28), (24, 50)])
    g.poly([(36, 18), (48, 8), (56, 16), (46, 28)]).disc(51, 13, 5)
    g.line([(34, 20), (44, 30)], 2, 'inlay').line([(17, 37), (27, 47)], 2, 'inlay')
    g.line([(5, 44), (11, 38)], 2.2).line([(7, 56), (16, 48)], 2.2).line([(20, 59), (26, 53)], 2.2)


def triple_bullet(g):
    for x, y, r in ((44, 16, 8), (28, 34, 7), (14, 50, 6)):
        g.disc(x, y, r).line([(x, y), (x - r * 2.0, y + r * 1.6)], r * 0.7)
    g.star(50, 44, 9, 2.2)


def gun(g):
    g.poly([(8, 20), (54, 20), (58, 24), (58, 31), (28, 31), (24, 36), (21, 54), (9, 54), (13, 32), (8, 29)])
    g.ring(30, 35, 5, 2).line([(26, 25.5), (52, 25.5)], 1.6, 'inlay')


def beam(g):
    g.poly([(4, 60), (40, 4), (60, 24)])
    g.poly([(14, 50), (44, 12), (52, 20)], 'inlay').poly([(16, 48), (46, 14), (50, 18)])
    g.star(13, 51, 13, 3.4)


def cannon(g):
    g.ring(22, 42, 15, 2.2).ring(22, 42, 9, 1.8)
    g.poly([(18, 38), (54, 3), (61, 10), (26, 46)])
    g.star(22, 42, 12, 3)


def pillar(g):
    g.poly([(25, 4), (39, 4), (43, 52), (21, 52)])
    g.arc(32, 52, 25, 0, 360, 2.8, ry=7).line([(32, 6), (32, 50)], 2.4, 'inlay')


def spire(g):
    """Stakes out of the ground."""
    for x, h, w in ((32, 52, 6), (18, 36, 5), (46, 38, 5), (8, 20, 4), (56, 22, 4)):
        g.poly([(x - w, 58), (x + (32 - x) * -0.10, 58 - h), (x + w, 58)])
        g.line([(x, 56), (x + (32 - x) * -0.06, 58 - h * 0.6)], 1.2, 'inlay')


def tree_bolt(g):
    bolt(g)
    g.line([(30, 34), (12, 22), (8, 10)], 3).line([(36, 30), (52, 40), (58, 54)], 3).line([(16, 25), (6, 28)], 2)


def bolt(g):
    g.poly([(36, 2), (14, 36), (29, 36), (22, 62), (50, 25), (34, 25), (46, 2)])


def flame(g):
    g.poly(_smooth([(31, 3), (36, 13), (46, 22), (52, 35), (50, 49), (40, 59), (27, 60), (16, 53), (12, 41), (15, 30), (21, 24), (22, 33), (27, 27), (30, 16)]))
    g.poly(_smooth([(33, 32), (37, 40), (41, 46), (39, 54), (32, 57), (25, 54), (24, 47), (29, 42)]), 'inlay')


def _smooth(pts, n=10):
    """A closed Catmull-Rom curve through the points."""
    out = []
    k = len(pts)
    for i in range(k):
        a, b, c, d = pts[i - 1], pts[i], pts[(i + 1) % k], pts[(i + 2) % k]
        for j in range(n):
            t = j / n
            out.append(tuple(0.5 * (2 * b[q] + (c[q] - a[q]) * t + (2 * a[q] - 5 * b[q] + 4 * c[q] - d[q]) * t * t
                                    + (3 * b[q] - a[q] - 3 * c[q] + d[q]) * t ** 3) for q in (0, 1)))
    return out


def rune_flame(g):
    g.poly(_smooth([(31, 3), (36, 13), (46, 22), (52, 35), (50, 49), (40, 59), (27, 60), (16, 53), (12, 41), (15, 30), (21, 24), (22, 33), (27, 27), (30, 16)]))
    g.line([(39, 29), (27, 42), (39, 55)], 3.6, 'inlay')


def rune(g):
    g.ring(32, 32, 27, 2.4)
    g.line([(24, 14), (24, 50)], 4).line([(24, 16), (42, 25), (24, 34)], 4).line([(28, 34), (43, 50)], 4)


def sun(g):
    g.disc(32, 32, 12)
    for i in range(12):
        a = math.radians(i * 30)
        r = 30 if i % 2 == 0 else 24
        b = 0.15
        g.poly([(32 + math.cos(a - b) * 16, 32 + math.sin(a - b) * 16), (32 + math.cos(a) * r, 32 + math.sin(a) * r),
                (32 + math.cos(a + b) * 16, 32 + math.sin(a + b) * 16)])
    g.ring(32, 32, 7, 1.6, 'inlay')


def moon(g):
    g.disc(30, 32, 25).disc(41, 26, 21, True)
    g.star(45, 24, 10, 2.4)


def star(g):
    g.star(32, 32, 29, 8, 4).star(32, 32, 16, 6, 4, -45)


def stars(g):
    g.star(26, 34, 23, 6, 4).star(50, 16, 12, 3, 4).star(52, 50, 8, 2, 4).star(12, 10, 7, 2, 4)


def starmine(g):
    for i in range(5):
        a = math.radians(-90 + i * 72)
        x, y = 32 + math.cos(a) * 20, 32 + math.sin(a) * 20
        g.disc(x, y, 6).line([(x, y), (32 + math.cos(a) * 9, 32 + math.sin(a) * 9)], 2.2)
    g.star(32, 32, 9, 3, 4)


def prism(g):
    g.poly([(32, 5), (46, 22), (40, 58), (24, 58), (18, 22)])
    g.line([(18, 22), (46, 22)], 1.6, 'inlay').line([(32, 5), (28, 22), (31, 58)], 1.6, 'inlay').line([(46, 22), (34, 58)], 1.2, 'inlay')
    g.line([(6, 22), (12, 26)], 2.2).line([(5, 40), (13, 40)], 2.2).line([(58, 22), (52, 26)], 2.2).line([(59, 40), (51, 40)], 2.2)


def jewel(g):
    g.poly([(18, 12), (46, 12), (59, 27), (32, 58), (5, 27)])
    g.line([(5, 27), (59, 27)], 1.8, 'inlay').line([(18, 12), (23, 27), (32, 57)], 1.8, 'inlay').line([(46, 12), (41, 27), (32, 57)], 1.8, 'inlay')
    g.line([(23, 27), (32, 12), (41, 27)], 1.6, 'inlay')


def kaleido(g):
    for i in range(6):
        a = math.radians(i * 60 - 90)
        x, y = 32 + math.cos(a) * 17, 32 + math.sin(a) * 17
        px, py = -math.sin(a) * 7, math.cos(a) * 7
        g.poly([(32 + math.cos(a) * 5, 32 + math.sin(a) * 5), (x + px, y + py), (32 + math.cos(a) * 30, 32 + math.sin(a) * 30), (x - px, y - py)])
        g.line([(32 + math.cos(a) * 9, 32 + math.sin(a) * 9), (32 + math.cos(a) * 26, 32 + math.sin(a) * 26)], 1.1, 'inlay')


def shield(g):
    g.poly([(32, 5), (55, 12), (54, 34), (32, 60), (10, 34), (9, 12)])
    g.poly([(32, 11), (49, 16), (48, 32), (32, 52), (16, 32), (15, 16)], 'inlay')
    g.poly([(32, 14), (46, 18), (45, 31), (32, 48), (19, 31), (18, 18)])
    g.line([(32, 14), (32, 47)], 2.2, 'inlay').line([(19, 26), (45, 26)], 2.2, 'inlay')


def wall(g):
    g.poly([(7, 22), (13, 22), (13, 14), (22, 14), (22, 22), (27, 22), (27, 8), (37, 8), (37, 22), (42, 22), (42, 14), (51, 14), (51, 22), (57, 22), (57, 56), (7, 56)])
    g.poly([(27, 56), (27, 44), (32, 37), (37, 44), (37, 56)], 'inlay')
    g.line([(9, 31), (55, 31)], 1.5, 'inlay').line([(17, 31), (17, 43)], 1.3, 'inlay').line([(47, 31), (47, 43)], 1.3, 'inlay')


def petals(g):
    for i in range(7):
        a = math.radians(i * 360 / 7 - 90)
        x, y = 32 + math.cos(a) * 18, 32 + math.sin(a) * 18
        px, py = -math.sin(a) * 8, math.cos(a) * 8
        g.poly([(32, 32), (x + px, y + py), (32 + math.cos(a) * 29, 32 + math.sin(a) * 29), (x - px, y - py)])
    g.disc(32, 32, 6, 'inlay')


def dome(g):
    g.arc(32, 48, 25, 180, 360, 3)
    g.arc(32, 48, 25, 0, 360, 2.6, ry=7)
    g.arc(32, 48, 14, 180, 360, 1.4).line([(32, 23), (32, 48)], 1.4)
    g.star(32, 12, 8, 2)


def rings3(g):
    """Three concentric boundaries, closing."""
    g.ring(32, 32, 28, 2.4).ring(32, 32, 19, 3).ring(32, 32, 10, 3.6).disc(32, 32, 3.5)


def yinyang(g):
    g.disc(32, 32, 26)
    d, _ = g._d('inlay')
    d.pieslice([6 * S, 6 * S, 58 * S, 58 * S], 90, 270, fill=255)
    g.disc(32, 19, 13, 'inlay')
    ImageDraw.Draw(g.inlay).ellipse([19 * S, 32 * S, 45 * S, 58 * S], fill=0)
    ImageDraw.Draw(g.inlay).ellipse([28 * S, 15 * S, 36 * S, 23 * S], fill=0)
    g.disc(32, 45, 4, 'inlay')


def cross(g):
    g.poly([(27, 8), (37, 8), (37, 22), (51, 22), (51, 32), (37, 32), (37, 56), (27, 56), (27, 32), (13, 32), (13, 22), (27, 22)])
    for i in range(8):
        a = math.radians(i * 45 + 22.5)
        g.line([(32 + math.cos(a) * 20, 27 + math.sin(a) * 20), (32 + math.cos(a) * 27, 27 + math.sin(a) * 27)], 1.8)


def heal(g):
    g.poly([(25, 12), (39, 12), (39, 25), (52, 25), (52, 39), (39, 39), (39, 52), (25, 52), (25, 39), (12, 39), (12, 25), (25, 25)])
    g.star(52, 12, 9, 2.2).star(12, 53, 7, 1.8)


def heart(g):
    g.disc(21, 24, 13).disc(43, 24, 13).poly([(9.5, 30), (32, 57), (54.5, 30), (32, 18)])
    g.line([(8, 33), (22, 33), (28, 22), (35, 44), (41, 33), (56, 33)], 2.2, 'inlay')


def hand(g):
    for x, t in ((17, 22), (26, 12), (35, 10), (44, 15)):
        g.line([(x, t), (x + (30 - x) * 0.15, 38)], 6.4)
    g.poly([(14, 34), (48, 32), (45, 52), (36, 58), (24, 58), (16, 48)]).line([(50, 32), (44, 46)], 6)
    g.ring(31, 44, 6, 1.6, 'inlay')


def fist(g):
    g.poly([(12, 24), (46, 20), (52, 28), (52, 44), (44, 52), (18, 52), (12, 44)])
    for x in (21, 30, 39):
        g.line([(x, 23), (x + 1, 36)], 1.8, 'inlay')
    g.line([(14, 37), (34, 37), (38, 43)], 1.8, 'inlay')
    for a in (-60, -35, -10):
        r = math.radians(a)
        g.line([(42 + math.cos(r) * 18, 26 + math.sin(r) * 18), (42 + math.cos(r) * 25, 26 + math.sin(r) * 25)], 2.2)


def claws(g):
    for i, (x, l) in enumerate(((14, 44), (26, 52), (38, 52), (50, 44))):
        g.curve((x + 9, 6 + (i in (0, 3)) * 4), (x + 2, 20), (x - 2, 36), (x - 8, 8 + l), 1, 1)
        for k in range(1, 20):
            t = k / 20
            u = 1 - t
            px = u ** 3 * (x + 9) + 3 * u * u * t * (x + 2) + 3 * u * t * t * (x - 2) + t ** 3 * (x - 8)
            py = u ** 3 * 8 + 3 * u * u * t * 20 + 3 * u * t * t * 36 + t ** 3 * (8 + l)
            g.disc(px, py, 3.0 * math.sin(PI * t) ** 0.7)


def fangs(g):
    """Two rows of teeth about to meet."""
    g.arc(32, -6, 34, 40, 140, 6).arc(32, 70, 34, 220, 320, 6)
    for x, l in ((13, 11), (22, 15), (32, 11), (42, 15), (51, 11)):
        y = -6 + math.sqrt(max(1, 34 * 34 - (x - 32) ** 2))
        g.poly([(x - 5, y - 1), (x + 5, y - 1), (x, y + l - 3)]).poly([(x - 5, 65 - y), (x + 5, 65 - y), (x, 67 - y - l)])


def eye(g):
    g.eye(32, 32, 28, 17, 10)


def cut_eye(g):
    """The eyes that see where things end."""
    g.eye(32, 32, 28, 17, 10)
    g.line([(10, 56), (40, 4)], 1.8).line([(26, 60), (56, 16)], 1.8).line([(6, 22), (54, 46)], 1.4)


def spiral_eye(g):
    g.eye(32, 32, 28, 18, 3)
    pts = [(32 + math.cos(t / 10) * t * 0.22, 32 + math.sin(t / 10) * t * 0.22) for t in range(0, 64)]
    g.disc(32, 32, 13).line(pts, 2.4, 'inlay')


def stone_eye(g):
    g.eye(32, 34, 28, 17, 10)
    for x, l in ((12, 10), (22, 16), (32, 18), (42, 16), (52, 10)):
        g.line([(x, 20 - l * 0.2), (x + (x - 32) * 0.2, 20 - l)], 2.2)


def scan(g):
    g.eye(32, 32, 20, 12, 7)
    for sx in (-1, 1):
        for sy in (-1, 1):
            g.line([(32 + sx * 27, 32 + sy * 14), (32 + sx * 27, 32 + sy * 27), (32 + sx * 14, 32 + sy * 27)], 2.6)


def skull(g):
    g.disc(32, 27, 21).poly([(20, 40), (44, 40), (42, 57), (22, 57)])
    g.disc(23, 29, 6, 'inlay').disc(41, 29, 6, 'inlay').poly([(32, 35), (28, 43), (36, 43)], 'inlay')
    for x in (27, 32, 37):
        g.line([(x, 49), (x, 57)], 1.5, 'inlay')


def mask(g):
    g.poly([(14, 8), (50, 8), (52, 30), (42, 50), (32, 59), (22, 50), (12, 30)])
    g.poly([(18, 24), (29, 28), (28, 33), (19, 30)], 'inlay').poly([(46, 24), (35, 28), (36, 33), (45, 30)], 'inlay')
    g.line([(24, 43), (40, 43)], 1.8, 'inlay').line([(32, 10), (32, 20)], 1.6, 'inlay')


def horned(g):
    mask(g)
    g.curve((16, 12), (4, 12), (4, 4), (8, -2), 7, 1).curve((48, 12), (60, 12), (60, 4), (56, -2), 7, 1)


def curse_star(g):
    """An ill star, hung upside down and dripping."""
    g.star(32, 26, 24, 10, 5, 90).disc(32, 26, 5, 'inlay')
    g.line([(16, 40), (16, 52)], 2.6).line([(48, 40), (48, 56)], 2.6).line([(32, 50), (32, 61)], 3)


def mist(g):
    g.disc(22, 26, 11).disc(38, 22, 14).disc(50, 30, 8).poly([(12, 26), (56, 26), (56, 37), (12, 37)]).disc(13, 31, 6)
    for y, x0, x1 in ((45, 8, 46), (53, 18, 58)):
        g.line([(x0, y), (x1, y)], 3)


def wind(g):
    g.arc(42, 20, 9, 90, -180, 3.4).line([(42, 29), (6, 29)], 3.4)
    g.arc(36, 48, 8, -90, 170, 3.4).line([(36, 40), (12, 40)], 3.4)
    g.line([(50, 36), (58, 36)], 3)


def hammer_wind(g):
    g.poly([(30, 10), (58, 32), (30, 54), (36, 40), (6, 46), (20, 32), (6, 18), (36, 24)])
    g.line([(24, 32), (50, 32)], 2, 'inlay')


def vortex(g):
    for k in range(3):
        a = k * 120
        pts = [(32 + math.cos(math.radians(a + t * 2.6)) * (4 + t * 0.25), 32 + math.sin(math.radians(a + t * 2.6)) * (4 + t * 0.25)) for t in range(0, 101)]
        g.line(pts, 4.2)


def ea(g):
    """Three drums turning against each other."""
    for y, w in ((14, 13), (27, 12), (40, 10)):
        g.poly([(32 - w, y - 5), (32 + w, y - 5), (32 + w - 1, y + 5), (32 - w + 1, y + 5)])
        g.line([(32 - w + 3, y + 3), (32 - w + 9, y - 3)], 1.8, 'inlay').line([(32 - 2, y + 3), (32 + 4, y - 3)], 1.8, 'inlay')
    g.poly([(25, 47), (39, 47), (32, 62)])
    g.arc(32, 28, 27, -50, 50, 2.6).arc(32, 28, 27, 130, 230, 2.6)


def gate(g):
    """Ripples in the air with a point coming through."""
    g.arc(32, 32, 27, 0, 360, 2, ry=27).ring(32, 32, 19, 2).ring(32, 32, 11, 2)
    g.blade(18, 46, 58, 6, 6, False, 0)


def rain(g):
    for x, y, l in ((12, 6, 22), (28, 2, 30), (46, 6, 24), (20, 34, 22), (38, 34, 26), (54, 30, 22)):
        g.poly([(x - 2.8, y), (x + 2.8, y), (x + 2.8, y + l * 0.7), (x, y + l), (x - 2.8, y + l * 0.7)])
        g.line([(x - 5, y + 3), (x + 5, y + 3)], 1.8)


def sword_hill(g):
    g.poly([(2, 58), (14, 46), (32, 40), (50, 46), (62, 58)])
    for x, y, h in ((32, 44, 36), (17, 50, 24), (47, 50, 24)):
        g.line([(x, y), (x, y - h * 0.62)], 3.6).line([(x - 5, y - h * 0.62), (x + 5, y - h * 0.62)], 2.4).line([(x, y - h * 0.62), (x, y - h)], 2.2)
    g.arc(10, 14, 7, 0, 360, 2.6).disc(54, 13, 4)


def drill(g):
    """The spiral sword."""
    g.poly([(56, 6), (24, 26), (36, 38)])
    for t in (0.25, 0.5, 0.75):
        x, y = 56 - 26 * t, 6 + 26 * t
        g.line([(x - 6 * t * 1.5, y - 2), (x + 3, y + 7 * t * 1.6)], 2, 'inlay')
    g.line([(30, 32), (12, 50)], 4).line([(20, 34), (30, 44)], 3.4)


def chain(g):
    for x, y in ((14, 50), (32, 32), (50, 14)):
        pts = []
        for i in range(37):
            a = i * 10
            u, v = math.cos(math.radians(a)) * 12, math.sin(math.radians(a)) * 6.6
            pts.append((x + (u + v) * 0.707, y + (v - u) * 0.707))
        g.line(pts, 4)


def shackle(g):
    """Shadow rising round a wrist."""
    for s in (-1, 1):
        g.curve((32 + s * 6, 60), (32 + s * 34, 50), (32 + s * 30, 22), (32 + s * 8, 24), 9, 1.4)
        g.curve((32 + s * 2, 60), (32 + s * 18, 44), (32 + s * 16, 20), (32 + s * 22, 6), 8, 1)
    g.disc(32, 34, 5)


def shadow(g):
    """Something tall that has no face, spilling over the floor."""
    g.poly(_smooth([(32, 4), (40, 10), (42, 21), (50, 30), (47, 44), (52, 53), (61, 59), (44, 57), (32, 61), (20, 57), (3, 59), (12, 53), (17, 44), (14, 30), (22, 21), (24, 10)]))
    g.poly([(25, 16), (31, 19), (26, 21)], 'inlay').poly([(39, 16), (33, 19), (38, 21)], 'inlay')
    for x in (24, 32, 40):
        g.line([(x, 32), (x + (x - 32) * 0.3, 50)], 1.8, 'inlay')


def cloak(g):
    """A figure half gone."""
    g.disc(24, 16, 9).poly([(10, 58), (15, 30), (24, 25), (33, 30), (36, 58)])
    for x, y, r in ((42, 18, 2.4), (46, 28, 3), (42, 38, 2.6), (48, 46, 3.2), (54, 22, 1.8), (55, 37, 2.2), (54, 54, 2)):
        g.disc(x, y, r)


def dash(g):
    for x in (8, 24, 40):
        g.poly([(x, 10), (x + 10, 10), (x + 22, 32), (x + 10, 54), (x, 54), (x + 12, 32)])


def boot(g):
    """Feet that leave the wind behind."""
    g.poly([(24, 8), (42, 8), (41, 34), (56, 44), (57, 54), (22, 54)])
    g.line([(24, 18), (42, 18)], 1.8, 'inlay').line([(23, 48), (56, 48)], 1.8, 'inlay')
    for y, w in ((22, 12), (32, 15), (42, 10)):
        g.line([(18 - w, y), (18, y)], 2.6)


def wings(g):
    for s in (-1, 1):
        for k, (l, a) in enumerate(((30, -50), (28, -25), (23, 0), (17, 24))):
            r = math.radians(a)
            g.line([(32 + s * 3, 30 + k * 4), (32 + s * (3 + math.cos(r) * l), 30 + k * 4 + math.sin(r) * l)], 5.4 - k * 0.6)
    g.line([(32, 22), (32, 52)], 4.4)


def horse(g):
    g.poly([(22, 58), (24, 40), (14, 40), (8, 32), (24, 14), (28, 4), (34, 12), (48, 22), (56, 58)])
    g.disc(25, 23, 2.2, 'inlay').line([(36, 16), (46, 32), (49, 56)], 2.2, 'inlay')


def wheel(g):
    g.ring(32, 32, 25, 5).ring(32, 32, 6, 4)
    for i in range(8):
        a = math.radians(i * 45)
        g.line([(32 + math.cos(a) * 7, 32 + math.sin(a) * 7), (32 + math.cos(a) * 23, 32 + math.sin(a) * 23)], 2.8)


def bird(g):
    """Wings up, seen from below as it turns."""
    g.poly(_smooth([(32, 24), (37, 28), (44, 18), (60, 8), (58, 20), (53, 29), (44, 36), (38, 41), (37, 47), (43, 58), (32, 54), (21, 58), (27, 47), (26, 41), (20, 36), (11, 29), (6, 20), (4, 8), (20, 18), (27, 28)]))
    g.disc(32, 22, 5).poly([(30, 18), (34, 18), (32, 10)])
    for s in (-1, 1):
        g.line([(32 + s * 10, 31), (32 + s * 22, 17)], 1.4, 'inlay').line([(32 + s * 8, 35), (32 + s * 19, 28)], 1.4, 'inlay')


def wire_bird(g):
    """A heron bent out of silver wire."""
    g.line([(4, 40), (22, 26), (30, 8), (36, 28), (58, 18), (42, 42), (46, 58), (30, 46), (20, 52), (24, 38), (4, 40)], 3)
    g.line([(22, 26), (42, 42)], 1.8).line([(36, 28), (24, 38)], 1.8).line([(36, 28), (30, 46)], 1.8)


def worm(g):
    g.curve((8, 50), (10, 20), (30, 22), (32, 38), 4, 11).curve((32, 38), (34, 58), (56, 52), (50, 18), 11, 12)
    g.disc(50, 17, 8).disc(50, 14, 3.6, 'inlay')
    for x, y in ((15, 34), (22, 29), (31, 36), (37, 48), (46, 46), (51, 34)):
        g.line([(x - 3.4, y - 2), (x + 3.4, y + 2)], 1.6, 'inlay')


def tentacles(g):
    for x, e, w in ((32, (30, 4), 11), (20, (6, 16), 9), (44, (58, 14), 9)):
        g.curve((x, 60), (x + (x - 32) * 1.2, 40), (2 * x - e[0], 24), e, w, 1.6)
        for t in (0.25, 0.45, 0.62):
            u = 1 - t
            px = u ** 3 * x + 3 * u * u * t * (x + (x - 32) * 1.2) + 3 * u * t * t * (2 * x - e[0]) + t ** 3 * e[0]
            py = u ** 3 * 60 + 3 * u * u * t * 40 + 3 * u * t * t * 24 + t ** 3 * e[1]
            g.disc(px, py, 1.7, 'inlay')


def snake(g):
    g.curve((10, 56), (60, 60), (60, 38), (32, 36), 4, 8).curve((32, 36), (8, 34), (10, 12), (38, 14), 8, 9)
    g.poly([(36, 7), (54, 12), (54, 18), (36, 22)]).disc(44, 12.6, 1.8, 'inlay').line([(54, 15), (62, 12)], 1.4).line([(54, 15), (62, 19)], 1.4)


def wolf(g):
    g.poly([(10, 6), (24, 18), (40, 18), (54, 6), (54, 34), (42, 46), (36, 60), (28, 60), (22, 46), (10, 34)])
    g.poly([(18, 30), (27, 33), (21, 37)], 'inlay').poly([(46, 30), (37, 33), (43, 37)], 'inlay').poly([(28, 52), (36, 52), (32, 57)], 'inlay')


def fox(g):
    g.poly([(5, 5), (23, 17), (41, 17), (59, 5), (57, 30), (45, 44), (32, 60), (19, 44), (7, 30)])
    g.poly([(11, 13), (20, 20), (13, 26)], 'inlay').poly([(53, 13), (44, 20), (51, 26)], 'inlay')
    g.poly([(17, 31), (27, 35), (20, 37)], 'inlay').poly([(47, 31), (37, 35), (44, 37)], 'inlay').poly([(28, 53), (36, 53), (32, 59)], 'inlay')


def lion(g):
    for i in range(12):
        a = math.radians(i * 30)
        g.disc(32 + math.cos(a) * 20, 32 + math.sin(a) * 20, 8)
    g.disc(32, 32, 18).ring(32, 32, 15, 1.8, 'inlay')
    g.disc(26, 29, 2.4, 'inlay').disc(38, 29, 2.4, 'inlay').poly([(28, 36), (36, 36), (32, 41)], 'inlay')


def golem(g):
    g.poly([(24, 5), (40, 5), (40, 18), (24, 18)]).poly([(13, 20), (51, 20), (47, 43), (17, 43)])
    g.poly([(4, 22), (11, 20), (12, 48), (3, 48)]).poly([(53, 20), (60, 22), (61, 48), (52, 48)])
    g.poly([(18, 45), (30, 45), (30, 60), (16, 60)]).poly([(34, 45), (46, 45), (48, 60), (34, 60)])
    g.line([(28, 12), (36, 12)], 2, 'inlay').ring(32, 31, 5, 2, 'inlay')


def doll(g):
    g.disc(32, 13, 9).poly([(22, 26), (42, 26), (39, 44), (25, 44)])
    for s in (-1, 1):
        g.line([(32 + s * 12, 28), (32 + s * 19, 40)], 4.4).disc(32 + s * 20, 43, 3.2).line([(32 + s * 5, 47), (32 + s * 7, 60)], 5)
        g.line([(32 + s * 20, 4), (32 + s * 12, 26)], 1.1)
    g.disc(32, 35, 3, 'inlay')


def spark_four(g):
    """Four elements about a hub."""
    for i, (x, y) in enumerate(((32, 12), (52, 32), (32, 52), (12, 32))):
        g.disc(x, y, 9)
    g.poly([(32, 6), (28, 15), (36, 15)], 'inlay').disc(52, 32, 4, 'inlay').line([(27, 52), (37, 52)], 2.4, 'inlay').ring(12, 32, 4, 1.8, 'inlay')
    g.ring(32, 32, 20, 1.8).star(32, 32, 9, 3)


def quicksilver(g):
    g.disc(28, 38, 18).arc(28, 38, 11, 170, 260, 2.4, 'inlay')
    g.curve((38, 24), (50, 14), (52, 8), (60, 6), 8, 1).curve((44, 40), (56, 40), (56, 34), (62, 32), 7, 1).curve((18, 24), (12, 14), (14, 8), (10, 4), 7, 1)


def clock(g):
    g.ring(32, 32, 25, 4)
    for i in range(12):
        a = math.radians(i * 30)
        g.line([(32 + math.cos(a) * 18, 32 + math.sin(a) * 18), (32 + math.cos(a) * 20.5, 32 + math.sin(a) * 20.5)], 2.2)
    g.line([(32, 17), (32, 32), (43, 38)], 3.4).disc(32, 32, 3.4)


def crown(g):
    g.poly([(8, 18), (20, 30), (32, 10), (44, 30), (56, 18), (51, 50), (13, 50)])
    for x, y in ((8, 16), (32, 8), (56, 16)):
        g.disc(x, y, 4)
    g.line([(15, 43), (49, 43)], 2.2, 'inlay').disc(32, 35, 3.4, 'inlay')


def flag(g):
    g.line([(14, 6), (14, 60)], 3.6)
    g.poly([(16, 8), (30, 12), (44, 8), (58, 12), (54, 24), (58, 38), (44, 34), (30, 38), (16, 34)])
    g.line([(36, 14), (36, 32)], 2.4, 'inlay').line([(28, 22), (44, 22)], 2.4, 'inlay')


def book(g):
    g.poly([(5, 14), (30, 18), (30, 54), (5, 48)]).poly([(59, 14), (34, 18), (34, 54), (59, 48)])
    for y in (25, 32, 39):
        g.line([(11, y), (25, y + 2)], 1.8, 'inlay').line([(53, y), (39, y + 2)], 1.8, 'inlay')
    g.star(32, 8, 8, 2)


def quill(g):
    g.curve((14, 56), (24, 40), (38, 22), (56, 6), 2, 13).line([(14, 56), (50, 12)], 1.6, 'inlay').line([(8, 60), (30, 60)], 2.2)


def pot(g):
    g.poly([(10, 28), (54, 28), (49, 52), (40, 58), (24, 58), (15, 52)]).line([(7, 27), (57, 27)], 4)
    for x in (22, 32, 42):
        g.curve((x, 20), (x - 6, 15), (x + 6, 11), (x, 4), 3, 2)


def cup(g):
    g.poly([(14, 8), (50, 8), (47, 26), (38, 35), (26, 35), (17, 26)]).line([(32, 35), (32, 52)], 4.4).line([(19, 55), (45, 55)], 4.4)
    g.arc(32, 8, 17, 0, 360, 2.2, 'inlay', ry=3.4)
    drop(g, 32, 22, 4.6, 'inlay')


def coin(g):
    g.disc(32, 32, 24).ring(32, 32, 19, 2, 'inlay').star(32, 32, 13, 5, 5, -90, 'inlay')


def fleece(g):
    """A ram's head for the golden fleece."""
    g.arc(18, 26, 11, 90, -190, 6).arc(46, 26, 11, 90, 370, 6)
    g.poly([(22, 18), (42, 18), (40, 40), (35, 56), (29, 56), (24, 40)]).disc(28, 32, 1.8, 'inlay').disc(36, 32, 1.8, 'inlay')


def rose(g):
    g.disc(32, 28, 21)
    pts = [(32 + math.cos(t / 7) * t * 0.25, 28 + math.sin(t / 7) * t * 0.25) for t in range(6, 74)]
    g.line(pts, 2.4, 'inlay')
    g.poly([(28, 48), (12, 44), (18, 56), (30, 60)]).poly([(36, 48), (52, 44), (46, 56), (34, 60)])


def leaf(g):
    g.curve((12, 54), (16, 22), (34, 10), (56, 8), 6, 1)
    g.poly([(12, 52), (12, 28), (26, 12), (56, 8), (52, 36), (36, 52)]).line([(10, 56), (46, 18)], 2.2, 'inlay')
    for t in (0.3, 0.5, 0.7):
        x, y = 10 + 36 * t, 56 - 38 * t
        g.line([(x, y), (x + 1, y - 12)], 1.5, 'inlay').line([(x, y), (x + 12, y - 1)], 1.5, 'inlay')


def tree(g):
    for y, w, h in ((4, 13, 17), (15, 18, 19), (28, 23, 21)):
        g.poly([(32, y), (32 + w, y + h), (32, y + h - 4), (32 - w, y + h)])
    g.poly([(28, 44), (36, 44), (38, 61), (26, 61)]).line([(32, 12), (32, 43)], 1.6, 'inlay')


def hood(g):
    g.poly([(32, 4), (50, 20), (56, 58), (8, 58), (14, 20)]).disc(32, 30, 11, 'inlay', 13)
    g.line([(26, 28), (29, 29)], 2.2).line([(38, 28), (35, 29)], 2.2)


def bomb(g):
    g.disc(28, 38, 19).poly([(36, 18), (44, 26), (48, 22), (40, 14)]).curve((45, 18), (50, 10), (54, 14), (57, 8), 2.6, 2)
    g.star(57, 8, 8, 2.2).arc(28, 38, 12, 180, 255, 2.2, 'inlay')


def note(g):
    g.disc(17, 48, 8, ry=6).disc(45, 42, 8, ry=6)
    g.line([(23, 47), (23, 14)], 3).line([(51, 41), (51, 8)], 3).poly([(21.6, 12), (52.4, 5), (52.4, 15), (21.6, 22)])


def horn(g):
    g.curve((8, 26), (14, 56), (36, 54), (50, 16), 3, 15).disc(51, 13, 8).disc(51, 12, 4.5, 'inlay', 3)
    g.arc(52, 12, 16, -30, 40, 2).line([(21, 43), (27, 37)], 1.6, 'inlay').line([(33, 45), (30, 38)], 1.6, 'inlay')


def roar(g):
    g.disc(16, 32, 9)
    for r in (18, 27, 36):
        g.arc(16, 32, r, -46, 46, 4)


def helm(g):
    g.poly([(32, 4), (50, 14), (52, 44), (40, 58), (24, 58), (12, 44), (14, 14)])
    g.poly([(18, 28), (46, 28), (44, 34), (34, 35), (34, 54), (30, 54), (30, 35), (20, 34)], 'inlay')
    g.line([(32, 6), (32, 24)], 2, 'inlay')


def armor(g):
    """A breastplate with its shoulders and fauld."""
    g.poly(_smooth([(17, 12), (26, 14), (32, 19), (38, 14), (47, 12), (49, 26), (45, 42), (32, 47), (19, 42), (15, 26)]))
    for s in (-1, 1):
        g.poly(_smooth([(32 + s * 16, 9), (32 + s * 27, 14), (32 + s * 29, 27), (32 + s * 20, 24)]))
        g.poly([(32 + s * 1, 50), (32 + s * 14, 46), (32 + s * 17, 60), (32 + s * 1, 62)])
    g.line([(32, 21), (32, 45)], 1.8, 'inlay').line([(20, 30), (30, 35)], 1.8, 'inlay').line([(44, 30), (34, 35)], 1.8, 'inlay')


def pelt(g):
    g.poly([(22, 6), (42, 6), (44, 16), (60, 12), (54, 30), (46, 34), (50, 60), (36, 48), (28, 48), (14, 60), (18, 34), (10, 30), (4, 12), (20, 16)])
    for x, y in ((26, 22), (38, 24), (30, 33), (36, 40)):
        g.line([(x - 2, y - 2), (x + 2, y + 3)], 1.8, 'inlay')


def belt(g):
    g.poly([(4, 24), (60, 24), (60, 40), (4, 40)]).disc(32, 32, 14).star(32, 32, 11, 4.5, 8, -90, 'inlay')
    g.line([(8, 28), (17, 28)], 1.4, 'inlay').line([(47, 28), (56, 28)], 1.4, 'inlay')


def gear(g):
    for i in range(8):
        a = math.radians(i * 45)
        g.line([(32 + math.cos(a) * 18, 32 + math.sin(a) * 18), (32 + math.cos(a) * 26, 32 + math.sin(a) * 26)], 8)
    g.disc(32, 32, 20).disc(32, 32, 8, True)


def brain_split(g):
    """One mind running as several."""
    for x, y, r in ((32, 16, 11), (15, 45, 11), (49, 45, 11)):
        g.poly([(x, y - r), (x + r, y), (x, y + r), (x - r, y)]).disc(x, y, 3, 'inlay')
    g.line([(26, 24), (20, 36)], 2).line([(38, 24), (44, 36)], 2).line([(26, 45), (38, 45)], 2)


def thread(g):
    g.curve((6, 50), (20, 6), (36, 62), (50, 18), 1.8, 1.8).curve((6, 58), (24, 18), (38, 66), (56, 26), 1.4, 1.4)
    g.poly([(46, 20), (60, 4), (53, 24)]).disc(8, 50, 3.4)


def three_keys(g):
    for a in (-28, 0, 28):
        r = math.radians(a - 90)
        c, s = math.cos(r), math.sin(r)
        bx, by = 32, 62
        g.blade(bx + c * 4, by + s * 4, bx + c * 58, by + s * 58, 5, True, 12)


def ball_blade(g):
    """A ball of metal with the answer standing out of it."""
    g.disc(22, 44, 14).ring(22, 44, 8, 2, 'inlay')
    g.poly([(29, 30), (60, 4), (36, 38)]).line([(34, 32), (52, 12)], 1.2, 'inlay')


def falling_knife(g):
    g.blade(46, 8, 24, 48, 7, True, 12)
    g.curve((6, 20), (14, 6), (30, 2), (40, 6), 1, 3).curve((58, 22), (58, 40), (46, 54), (30, 58), 3, 1)


def needle_coffin(g):
    g.poly([(22, 4), (42, 4), (52, 18), (44, 60), (20, 60), (12, 18)]).line([(32, 12), (32, 50)], 3, 'inlay').line([(23, 22), (41, 22)], 3, 'inlay')


def bayonet(g):
    g.poly([(8, 50), (14, 56), (34, 40), (28, 32)]).poly([(28, 32), (34, 40), (60, 6)]).ring(22, 46, 4, 2, 'inlay')
    g.star(52, 48, 10, 2.6).line([(34, 34), (54, 12)], 1.2, 'inlay')


def egg(g):
    g.disc(32, 35, 17, False, 22).line([(16, 34), (23, 29), (28, 37), (35, 29), (41, 37), (48, 31)], 2.4, 'inlay')
    g.disc(26, 24, 2.2, 'inlay').disc(38, 24, 2.2, 'inlay')


def twins(g):
    for x in (20, 44):
        g.disc(x, 20, 10).poly([(x - 11, 56), (x - 7, 32), (x + 7, 32), (x + 11, 56)])
        g.disc(x - 3.4, 19, 1.6, 'inlay').disc(x + 3.4, 19, 1.6, 'inlay').line([(x - 3, 25), (x + 3, 25)], 1.4, 'inlay')


def bridge(g):
    g.line([(3, 42), (61, 42)], 4.4)
    for x in (18, 46):
        g.poly([(x - 5, 12), (x, 4), (x + 5, 12), (x + 5, 58), (x - 5, 58)])
    g.curve((18, 14), (26, 34), (38, 34), (46, 14), 2, 2).arc(32, 58, 10, 180, 360, 2.4)


def fool(g):
    """A trap made ready: the lance that topples whatever it touches."""
    spear(g)
    g.curve((46, 58), (64, 54), (60, 36), (48, 40), 3, 2).poly([(42, 36), (51, 34), (50, 45)])


def city(g):
    g.poly([(4, 40), (60, 40), (46, 54), (32, 60), (18, 54)])
    for x, w, h in ((14, 4, 14), (24, 4, 24), (33, 5, 32), (43, 4, 22), (52, 3, 12)):
        g.poly([(x - w, 40), (x - w, 42 - h), (x, 36 - h), (x + w, 42 - h), (x + w, 40)])
    g.line([(10, 45), (54, 45)], 1.6, 'inlay')


def ark(g):
    g.poly([(3, 36), (61, 36), (52, 54), (12, 54)]).poly([(16, 34), (16, 22), (32, 13), (48, 22), (48, 34)])
    g.line([(8, 43), (56, 43)], 1.8, 'inlay').poly([(28, 34), (28, 26), (36, 26), (36, 34)], 'inlay')
    g.curve((4, 60), (16, 54), (24, 66), (34, 59), 2.6, 2.6).curve((34, 59), (44, 54), (52, 64), (60, 58), 2.6, 2.6)


def planet(g):
    g.disc(32, 32, 17).arc(32, 32, 11, 190, 260, 2.2, 'inlay')
    g.arc(32, 32, 30, 20, 340, 2.8, ry=9)


def atom(g):
    for a in (0, 60, 120):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        g.line([(32 + math.cos(t / 12 * PI) * 28 * c - math.sin(t / 12 * PI) * 10 * s,
                 32 + math.cos(t / 12 * PI) * 28 * s + math.sin(t / 12 * PI) * 10 * c) for t in range(25)], 2.4)
    g.disc(32, 32, 6)


def bell(g):
    g.poly([(32, 6), (42, 14), (46, 38), (54, 48), (10, 48), (18, 38), (22, 14)]).disc(32, 53, 5).line([(16, 42), (48, 42)], 2, 'inlay')


def chevrons_up(g):
    for y in (8, 24, 40):
        g.poly([(32, y), (54, y + 14), (54, y + 21), (32, y + 8), (10, y + 21), (10, y + 14)])


def recover(g):
    g.arc(32, 32, 22, -50, 230, 5.2).poly([(38, 2), (54, 14), (36, 24)]).poly([(29, 26), (35, 26), (35, 32), (41, 32), (41, 38), (35, 38), (35, 44), (29, 44), (29, 38), (23, 38), (23, 32), (29, 32)])


def cards(g):
    for a, x in ((-18, 18), (0, 32), (18, 46)):
        r = math.radians(a)
        c, s = math.cos(r), math.sin(r)
        p = [(-9, -18), (9, -18), (9, 18), (-9, 18)]
        g.poly([(x + u * c - v * s, 32 + abs(a) * 0.2 + u * s + v * c) for u, v in p])
        g.star(x, 32 + abs(a) * 0.2, 6, 2.4, 4, a - 90, 'inlay')


def butterfly(g):
    for s in (-1, 1):
        g.poly([(32, 30), (32 + s * 10, 8), (32 + s * 28, 8), (32 + s * 27, 28), (32 + s * 12, 34)])
        g.poly([(32, 33), (32 + s * 14, 36), (32 + s * 24, 46), (32 + s * 16, 58), (32 + s * 5, 48)])
        g.disc(32 + s * 18, 18, 4, 'inlay').disc(32 + s * 14, 46, 3, 'inlay')
    g.line([(32, 18), (32, 50)], 3.4)


def scales(g):
    g.line([(32, 8), (32, 56)], 3).line([(10, 16), (54, 16)], 3).line([(22, 58), (42, 58)], 3.6)
    for x in (12, 52):
        g.line([(x, 16), (x - 7, 36)], 1.4).line([(x, 16), (x + 7, 36)], 1.4).arc(x, 36, 8, 0, 180, 4)


def dragon(g):
    g.poly([(6, 24), (24, 18), (34, 4), (38, 16), (54, 6), (52, 22), (60, 34), (46, 52), (30, 60), (34, 46), (20, 44), (4, 34)])
    g.poly([(30, 24), (40, 22), (36, 29)], 'inlay').line([(8, 33), (28, 35)], 1.8, 'inlay').line([(48, 24), (44, 42)], 1.8, 'inlay')


# ------------------------------------------------------------------------------------------ who wears which
CRAFTS = dict(
    gandr=curse_orb, reinforcement=circuit_sword, analysis=scan, healing=heal, suggestion=spiral_eye, bounded_field=dome,
    jewel=jewel, finn_shot=great_orb, drain=drops_in, worm_swarm=worm, storch_ritter=wire_bird, volumen_hydrargyrum=quicksilver,
    time_alter=clock, rune_fire=rune_flame, magic_bullet=triple_bullet, black_keys=three_keys, baptism_rite=cross,
    curse=curse_star, bronze_link=chain, ploy=egg, projection=wire_sword, origin_bullet=bullet, mystic_eyes=cut_eye,
    shadow_bind=shackle, unlimited_blade_works=sword_hill, familiar=bird, golem=golem, elemental=spark_four, stasis=rings3,
    blood_offering=blood, bajiquan=fist, fragarach=ball_blade, plunder=claws, ether_lite=thread, divided_thought=brain_split,
    gokushi=falling_knife, hachitensho=many_slash)

# skill 1, 2, 3, ... of each Servant, then the Noble Phantasm
SERVANTS = dict(
    alcides=([poison_arrow, boot, pelt], bow),
    arthur=([dash, hammer_wind, shield], beam),
    assassin_alamut=([falling_knife, cloak, mist], mask),
    cu_chulainn=([wind, heart, rune], barbed_spear),
    dumas=([wall, pot, helm], quill),
    emiya=([swords, drill, eye], sword_hill),
    enkidu=([chain, roar, leaf], spire),
    hassan=([falling_knife, hand, cloak], heart),
    hassan_true=([cloak, slash, shadow], mask),
    humbaba=([roar, tree, fist], tree),
    prelati=([butterfly, spiral_eye, shadow], city),
    watcher=([eye, shadow, scales], scan),
    angra_mainyu=([fangs, curse_star, moon], mask),
    gilgamesh=([gate, eye, coin], ea),
    heracles=([armor, roar, tri_slash], many_slash),
    hippolyta=([thrown_spear, belt, horse], claws),
    jack=([mist, horned, falling_knife], claws),
    kojiro=([moon, eye], tri_slash),
    medea=([book, fleece, vortex], bolt),
    medusa=([stone_eye, dome, horse], horse),
    pale_rider=([skull, curse_star, shadow], skull),
    richard=([crown, sword, lion], beam),
    artoria_alter=([dash, dragon, eye], beam),
    lancelot_berserker=([hand, sword, swords], slash),
    diarmuid=([spear, spear, eye], two_spears),
    iskandar=([wheel, crown, flag], flag),
    gilles=([tentacles, book, shackle], book),
    kirei_assassin=([three_keys, heal, fist], cross),
    lancelot_saber=([sword, hand, swords], slash),
    emiya_assassin=([cloak, gun, cup], clock),
    alice_kuonji=([moon, twins, bridge, bird, egg], mist),
    touko_aozaki=([doll, eye, sun], wolf),
    soujuurou=([fist, tree, bell], fist),
    araya_souren=([rings3, yinyang, hand], rings3),
    tsubaki=([butterfly, skull, tree], skull),
    zelretch=([kaleido, prism, gate], kaleido),
    aoko=([cannon, starmine, orb], stars),
    achilles=([boot, wheel, shield], wheel),
    arcueid=([claws, city, moon], chain),
    astolfo=([wings, book, fool], horn),
    ciel=([bayonet, three_keys, cross], needle_coffin),
    fran=([bolt, fist, burst], tree_bolt),
    gawain=([sun, beam, armor], sun),
    jeanne=([flag, cross, eye], flag),
    karna=([armor, beam, eye], spear),
    mash=([shield, wall, armor], wall),
    mordred=([bolt, helm, crown], beam),
    nero=([crown, rose, flame], city),
    orion=([bow, heart, eye], bow),
    robin_hood=([bomb, poison_arrow, hood], tree),
    sakura_alter=([shadow, shackle, tentacles], shadow),
    semiramis=([bird, cup, snake], city),
    shiki_ryougi=([falling_knife, cut_eye, yinyang], cut_eye),
    shiki_tohno=([cut_eye, falling_knife, iai], cut_eye),
    shinji=([book, chain, boot], book),
    siegfried=([coin, recover, dragon], beam),
    taiga=([lion, sword, roar], many_slash),
    tamamo=([cards, flame, fox], fox),
    vlad_apocrypha=([spire, wings, cross], spire),
    zouken=([worm, recover, drops_in], worm),
    altera=([crown, armor, star], sword),
    lord_logres=([dragon, shield, wings], beam),
    kawakami_gensai=([cross_slash, iai, snake], iai),
    lilith=([moon, wings, heart], butterfly),
    metatron_jeanne=([book, wings, scales], wings),
    u_olga_marie=([burst, atom, planet], planet),
    nemo_noah=([ark, dome, jewel], ark),
    oberon=([moon, bird, butterfly], vortex),
    castoria=([star, shield, sword], stars),
    morgan=([crown, shield, pillar], spire))

EXTRA = {}


def colours(path, pattern):
    """id -> rgb, read from the enums so an icon always wears its owner's colour."""
    src = open(path, encoding='utf-8').read()
    return {m[0]: tuple(bytes.fromhex(m[1])) for m in re.findall(pattern, src, re.S)}


def lift(rgb):
    """Black magecraft still has to be seen on a dark wheel."""
    top = max(rgb)
    if top >= 190:
        return rgb
    k = 190 / max(1, top)
    return tuple(int(min(255, c * k * 0.82 + 34)) for c in rgb)


def main():
    crafts = colours('src/main/java/com/grailwar/magus/Spell.java', r'\("([a-z_]+)", Kind\.\w+,[^;]*?0xFF([0-9A-F]{6})\)')
    crafts = {k: v for k, v in crafts.items()}
    owners = colours('src/main/java/com/grailwar/core/ServantType.java', r'\("([a-z_]+)", ServantClass\.\w+,.*?0xFF([0-9A-F]{6})')
    jobs = []
    for name, rgb in crafts.items():
        if name not in CRAFTS:
            sys.exit(f'no glyph for the craft {name}')
        jobs.append((f'spell/{name}', CRAFTS[name], rgb))
    for name, rgb in owners.items():
        if name not in SERVANTS:
            sys.exit(f'no glyphs for the Servant {name}')
        skills, np = SERVANTS[name]
        for i, f in enumerate(skills + EXTRA.get(name, [])):
            jobs.append((f'skill/{name}_{i + 1}', f, rgb))
        jobs.append((f'skill/{name}_np', np, (255, 205, 92)))
    made = []
    for path, f, rgb in jobs:
        g = Glyph()
        f(g)
        im = g.finish(lift(rgb))
        p = f'{OUT}/{path}.png'
        os.makedirs(os.path.dirname(p), exist_ok=True)
        im.save(p, optimize=True)
        made.append((path, im))
    print(len(made), 'icons')
    if '--sheet' in sys.argv:
        cols = 16
        sheet = Image.new('RGBA', (cols * 74, (len(made) + cols - 1) // cols * 74), (22, 18, 26, 255))
        for i, (_, im) in enumerate(made):
            sheet.alpha_composite(im, (i % cols * 74 + 5, i // cols * 74 + 5))
        sheet.save(sys.argv[sys.argv.index('--sheet') + 1])


if __name__ == '__main__':
    main()
