"""Procedural generator for Grail War VFX / particle / GUI textures.

All textures are original procedural art. Run:  python tools/gen_fx_textures.py
Outputs into src/main/resources/assets/grailwar/...
"""
import json
import math
import os
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "grailwar")
TEX = os.path.join(ROOT, "textures")
rng = random.Random(1337)
nrng = np.random.default_rng(1337)


def out(path, img):
    full = os.path.join(TEX, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)


def ss_canvas(size, ss=4):
    return Image.new("RGBA", (size * ss, size * ss), (0, 0, 0, 0)), ss


def finish(img, size):
    return img.resize((size, size), Image.LANCZOS)


def add_glow(img, radius, strength=1.0):
    """Adds a soft bloom halo under the drawn lines (alpha-based)."""
    a = img.split()[3]
    blur = a.filter(ImageFilter.GaussianBlur(radius))
    arr = np.array(blur).astype(np.float32) * strength
    base = np.array(img).astype(np.float32)
    alpha = np.maximum(base[..., 3], np.clip(arr * 0.85, 0, 255))
    rgb = base[..., :3]
    # glow is white
    mask = base[..., 3:4] / 255.0
    rgb = rgb * mask + 255 * (1 - mask)
    res = np.dstack([rgb, alpha]).clip(0, 255).astype(np.uint8)
    return Image.fromarray(res, "RGBA")


def radial(size, fn):
    y, x = np.mgrid[0:size, 0:size].astype(np.float32)
    c = (size - 1) / 2
    r = np.sqrt((x - c) ** 2 + (y - c) ** 2) / (size / 2)
    return fn(r, x - c, y - c)


def gray_alpha(alpha, rgb=(255, 255, 255)):
    alpha = np.clip(alpha, 0, 1)
    h, w = alpha.shape
    arr = np.zeros((h, w, 4), np.uint8)
    arr[..., 0] = rgb[0]
    arr[..., 1] = rgb[1]
    arr[..., 2] = rgb[2]
    arr[..., 3] = (alpha * 255).astype(np.uint8)
    return Image.fromarray(arr, "RGBA")


def tile_noise(size, scale, seed):
    g = np.random.default_rng(seed)
    f = g.normal(size=(size, size)) + 1j * g.normal(size=(size, size))
    fy = np.fft.fftfreq(size)[:, None]
    fx = np.fft.fftfreq(size)[None, :]
    k = np.sqrt(fx ** 2 + fy ** 2) + 1e-6
    spec = f / (k ** scale)
    spec[0, 0] = 0
    n = np.real(np.fft.ifft2(spec))
    n = (n - n.min()) / (n.max() - n.min())
    return n


# --------------------------------------------------------------------------- glyphs
def glyph_strokes(seed, style="arcane"):
    """Returns a list of polylines in unit square for an original glyph."""
    g = random.Random(seed)
    strokes = []
    if style == "rune":
        # straight-line runic glyph: one stem + 1-3 branches
        strokes.append([(0.5, 0.05), (0.5, 0.95)])
        for _ in range(g.randint(1, 3)):
            y0 = g.uniform(0.1, 0.7)
            side = g.choice([-1, 1])
            y1 = y0 + g.uniform(-0.3, 0.3)
            strokes.append([(0.5, y0), (0.5 + side * 0.38, min(0.95, max(0.05, y1)))])
        if g.random() < 0.3:
            strokes.append([(0.15, 0.5), (0.85, 0.5)])
    elif style == "greek":
        pts = [(g.uniform(0.1, 0.9), g.uniform(0.1, 0.9)) for _ in range(3)]
        strokes.append(pts)
        if g.random() < 0.6:
            strokes.append([(0.2, g.uniform(0.2, 0.8)), (0.8, g.uniform(0.2, 0.8))])
        if g.random() < 0.4:
            cx, cy = g.uniform(0.3, 0.7), g.uniform(0.3, 0.7)
            r = 0.18
            strokes.append([(cx + r * math.cos(t / 8 * math.tau), cy + r * math.sin(t / 8 * math.tau)) for t in range(9)])
    else:  # arcane curly
        n = g.randint(2, 3)
        for _ in range(n):
            cx, cy = g.uniform(0.25, 0.75), g.uniform(0.25, 0.75)
            r = g.uniform(0.15, 0.35)
            a0 = g.uniform(0, math.tau)
            sweep = g.uniform(math.pi * 0.6, math.pi * 1.6)
            strokes.append([(cx + r * math.cos(a0 + sweep * t / 10), cy + r * math.sin(a0 + sweep * t / 10)) for t in range(11)])
        strokes.append([(g.uniform(0.1, 0.4), g.uniform(0.1, 0.9)), (g.uniform(0.6, 0.9), g.uniform(0.1, 0.9))])
    return strokes


def draw_glyph_band(draw, c, r_in, r_out, count, seed, style, width, rotate_glyphs=True):
    for i in range(count):
        ang = i / count * math.tau
        strokes = glyph_strokes(seed * 100 + i, style)
        gh = (r_out - r_in)
        gw = gh * 0.8
        rm = (r_in + r_out) / 2
        for s in strokes:
            pts = []
            for (u, v) in s:
                # local glyph space -> tangent/normal space
                lx = (u - 0.5) * gw
                ly = (0.5 - v) * gh
                rr = rm + ly
                a = ang + lx / rm
                pts.append((c + rr * math.cos(a), c + rr * math.sin(a)))
            draw.line(pts, fill=(255, 255, 255, 255), width=width, joint="curve")


def ring(draw, c, r, width, fill=(255, 255, 255, 255)):
    draw.ellipse([c - r, c - r, c + r, c + r], outline=fill, width=width)


def star_polygon(c, r, n, step, rot=-math.pi / 2):
    pts = [(c + r * math.cos(rot + i * math.tau / n), c + r * math.sin(rot + i * math.tau / n)) for i in range(n)]
    lines = []
    for i in range(n):
        lines.append((pts[i], pts[(i + step) % n]))
    return pts, lines


# --------------------------------------------------------------------------- magic circles
def circle_summon(size=512):
    img, ss = ss_canvas(size, 2)
    S = size * ss
    d = ImageDraw.Draw(img)
    c = S / 2
    R = S / 2 - 6 * ss
    w = max(2, int(2.2 * ss))
    ring(d, c, R, w * 2)
    ring(d, c, R * 0.955, w)
    draw_glyph_band(d, c, R * 0.80, R * 0.94, 42, 7, "arcane", w)
    ring(d, c, R * 0.79, w)
    ring(d, c, R * 0.765, max(1, w // 2))
    # heptagram (7 classes)
    pts, lines = star_polygon(c, R * 0.76, 7, 3)
    for a, b in lines:
        d.line([a, b], fill=(255, 255, 255, 255), width=w)
    _, lines2 = star_polygon(c, R * 0.76, 7, 2)
    for a, b in lines2:
        d.line([a, b], fill=(255, 255, 255, 200), width=max(1, w // 2))
    for p in pts:
        rr = R * 0.07
        d.ellipse([p[0] - rr, p[1] - rr, p[0] + rr, p[1] + rr], outline=(255, 255, 255, 255), width=w)
        d.ellipse([p[0] - rr * 0.45, p[1] - rr * 0.45, p[0] + rr * 0.45, p[1] + rr * 0.45], fill=(255, 255, 255, 255))
    ring(d, c, R * 0.42, w)
    draw_glyph_band(d, c, R * 0.30, R * 0.40, 21, 11, "rune", max(1, w * 3 // 4))
    ring(d, c, R * 0.29, w)
    # inner triangle pair
    for rot in (-math.pi / 2, math.pi / 2):
        tp = [(c + R * 0.27 * math.cos(rot + i * math.tau / 3), c + R * 0.27 * math.sin(rot + i * math.tau / 3)) for i in range(3)]
        d.polygon(tp, outline=(255, 255, 255, 255), width=w)
    ring(d, c, R * 0.08, w)
    # radial tick marks
    for i in range(84):
        a = i / 84 * math.tau
        l0, l1 = R * 0.965, R * (0.99 if i % 7 == 0 else 0.978)
        d.line([(c + l0 * math.cos(a), c + l0 * math.sin(a)), (c + l1 * math.cos(a), c + l1 * math.sin(a))], fill=(255, 255, 255, 255), width=w)
    img = finish(img, size)
    return add_glow(img, 3, 0.9)


def circle_caster(size=512):
    img, ss = ss_canvas(size, 2)
    S = size * ss
    d = ImageDraw.Draw(img)
    c = S / 2
    R = S / 2 - 6 * ss
    w = max(2, int(2 * ss))
    ring(d, c, R, w)
    ring(d, c, R * 0.97, w)
    draw_glyph_band(d, c, R * 0.83, R * 0.95, 36, 21, "greek", w)
    ring(d, c, R * 0.82, w)
    # hexagram + square
    for rot in (-math.pi / 2, math.pi / 2):
        tp = [(c + R * 0.8 * math.cos(rot + i * math.tau / 3), c + R * 0.8 * math.sin(rot + i * math.tau / 3)) for i in range(3)]
        d.polygon(tp, outline=(255, 255, 255, 255), width=w)
    for rot in (0, math.pi / 4):
        sp = [(c + R * 0.56 * math.cos(rot + i * math.tau / 4), c + R * 0.56 * math.sin(rot + i * math.tau / 4)) for i in range(4)]
        d.polygon(sp, outline=(255, 255, 255, 220), width=max(1, w // 2))
    ring(d, c, R * 0.4, w)
    draw_glyph_band(d, c, R * 0.27, R * 0.38, 12, 33, "greek", max(1, w * 3 // 4))
    ring(d, c, R * 0.26, w)
    # eye-like center
    d.ellipse([c - R * 0.16, c - R * 0.08, c + R * 0.16, c + R * 0.08], outline=(255, 255, 255, 255), width=w)
    d.ellipse([c - R * 0.05, c - R * 0.05, c + R * 0.05, c + R * 0.05], fill=(255, 255, 255, 255))
    for i in range(6):
        a = i / 6 * math.tau - math.pi / 2
        p = (c + R * 0.8 * math.cos(a), c + R * 0.8 * math.sin(a))
        rr = R * 0.05
        d.ellipse([p[0] - rr, p[1] - rr, p[0] + rr, p[1] + rr], fill=(255, 255, 255, 255))
    img = finish(img, size)
    return add_glow(img, 3, 0.9)


def circle_rune(size=256):
    img, ss = ss_canvas(size, 3)
    S = size * ss
    d = ImageDraw.Draw(img)
    c = S / 2
    R = S / 2 - 4 * ss
    w = max(2, int(1.6 * ss))
    ring(d, c, R, w)
    draw_glyph_band(d, c, R * 0.72, R * 0.94, 16, 5, "rune", w)
    ring(d, c, R * 0.7, w)
    for i in range(8):
        a = i / 8 * math.tau
        d.line([(c + R * 0.2 * math.cos(a), c + R * 0.2 * math.sin(a)), (c + R * 0.68 * math.cos(a), c + R * 0.68 * math.sin(a))], fill=(255, 255, 255, 200), width=max(1, w // 2))
    ring(d, c, R * 0.2, w)
    img = finish(img, size)
    return add_glow(img, 2, 0.8)


def circle_blood(size=512):
    """Rider's temple / pegasus summoning circle - serpentine motif."""
    img, ss = ss_canvas(size, 2)
    S = size * ss
    d = ImageDraw.Draw(img)
    c = S / 2
    R = S / 2 - 6 * ss
    w = max(2, int(2.4 * ss))
    ring(d, c, R, w)
    ring(d, c, R * 0.93, w)
    # serpent sine ring
    pts = []
    for i in range(721):
        a = i / 720 * math.tau
        rr = R * (0.86 + 0.045 * math.sin(a * 18))
        pts.append((c + rr * math.cos(a), c + rr * math.sin(a)))
    d.line(pts, fill=(255, 255, 255, 255), width=w)
    pts = []
    for i in range(721):
        a = i / 720 * math.tau
        rr = R * (0.86 + 0.045 * math.sin(a * 18 + math.pi))
        pts.append((c + rr * math.cos(a), c + rr * math.sin(a)))
    d.line(pts, fill=(255, 255, 255, 180), width=max(1, w // 2))
    ring(d, c, R * 0.78, w)
    # eye in the middle with rays
    for i in range(24):
        a = i / 24 * math.tau
        d.line([(c + R * 0.35 * math.cos(a), c + R * 0.35 * math.sin(a)), (c + R * 0.74 * math.cos(a), c + R * 0.74 * math.sin(a))], fill=(255, 255, 255, 160), width=max(1, w // 2))
    pts2, lines = star_polygon(c, R * 0.74, 5, 2)
    for a, b in lines:
        d.line([a, b], fill=(255, 255, 255, 255), width=w)
    ring(d, c, R * 0.33, w)
    d.ellipse([c - R * 0.25, c - R * 0.11, c + R * 0.25, c + R * 0.11], outline=(255, 255, 255, 255), width=w)
    d.ellipse([c - R * 0.04, c - R * 0.1, c + R * 0.04, c + R * 0.1], fill=(255, 255, 255, 255))
    img = finish(img, size)
    return add_glow(img, 3, 0.9)


# --------------------------------------------------------------------------- misc fx
def gate_ripple(size=256):
    def f(r, x, y):
        ang = np.arctan2(y, x)
        rings = 0.5 + 0.5 * np.cos(r * 34 - 0.0 + 0.15 * np.sin(ang * 9))
        rings = rings ** 3
        core = np.exp(-(r / 0.25) ** 2)
        edge = np.clip(1 - (r - 0.82) / 0.18, 0, 1)
        a = (rings * 0.75 + core) * edge
        a *= np.clip(r * 3, 0.35, 1)
        return np.clip(a + core * 0.5, 0, 1)
    return gray_alpha(radial(size, f))


def shockwave(size=256):
    n = tile_noise(size, 1.6, 5)
    def f(r, x, y):
        band = np.exp(-((r - 0.86) / 0.07) ** 2)
        inner = np.clip((r - 0.45) / 0.41, 0, 1) ** 2.5 * 0.5
        a = (band + inner) * (0.75 + 0.5 * n)
        a[r > 1] = 0
        return np.clip(a, 0, 1)
    return gray_alpha(radial(size, f))


def soft_glow(size=128, power=2.2):
    return gray_alpha(radial(size, lambda r, x, y: np.clip(1 - r, 0, 1) ** power))


def flare_star(size=128):
    def f(r, x, y):
        ax = np.abs(x) / (size / 2)
        ay = np.abs(y) / (size / 2)
        streak = np.exp(-ay / 0.025) * np.clip(1 - ax, 0, 1) ** 1.5 + np.exp(-ax / 0.025) * np.clip(1 - ay, 0, 1) ** 1.5
        d1 = np.abs(x + y) / (size / 2) / 1.414
        d2 = np.abs(x - y) / (size / 2) / 1.414
        diag = (np.exp(-d1 / 0.02) + np.exp(-d2 / 0.02)) * np.clip(1 - r, 0, 1) ** 3 * 0.5
        core = np.exp(-(r / 0.12) ** 2)
        halo = np.clip(1 - r, 0, 1) ** 4 * 0.5
        return np.clip(streak + diag + core + halo, 0, 1)
    return gray_alpha(radial(size, f))


def beam_texture(w=64, h=256):
    """Tileable (vertically) energy streak texture. U across width, V along beam."""
    n = tile_noise(256, 1.2, 9)
    n = np.array(Image.fromarray((n * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)).astype(np.float32) / 255
    # stretch streaks along V
    streak = tile_noise(256, 1.8, 10)
    streak = np.array(Image.fromarray((streak * 255).astype(np.uint8)).resize((w, h // 4), Image.BICUBIC).resize((w, h), Image.BICUBIC)).astype(np.float32) / 255
    x = np.linspace(-1, 1, w)[None, :]
    across = np.clip(1 - np.abs(x), 0, 1) ** 0.8
    a = across * (0.45 + 0.55 * (0.6 * n + 0.4 * streak))
    a = a ** 1.1
    return gray_alpha(np.broadcast_to(a, (h, w)).copy())


def slash_texture(w=256, h=64):
    """U = along arc (0 start, 1 end), V = across thickness (0 outer edge, 1 inner)."""
    u = np.linspace(0, 1, w)[None, :]
    v = np.linspace(0, 1, h)[:, None]
    edge = np.exp(-(v / 0.08)) + 0.6 * np.exp(-(v / 0.25))
    body = np.clip(1 - v, 0, 1) ** 2 * 0.6
    along = np.sin(np.clip(u, 0, 1) * math.pi) ** 0.6
    streaks = tile_noise(256, 1.5, 13)
    streaks = np.array(Image.fromarray((streaks * 255).astype(np.uint8)).resize((w, 8), Image.BICUBIC).resize((w, h), Image.BICUBIC)).astype(np.float32) / 255
    a = (edge + body * (0.5 + streaks)) * along
    return gray_alpha(np.clip(a, 0, 1))


def hex_texture(size=128):
    img, ss = ss_canvas(size, 4)
    S = size * ss
    d = ImageDraw.Draw(img)
    r = S / 6
    hw = math.sqrt(3) * r
    w = max(2, int(1.2 * ss))
    for row in range(-1, 8):
        for col in range(-1, 8):
            cx = col * hw + (row % 2) * hw / 2
            cy = row * r * 1.5
            pts = [(cx + r * math.cos(math.pi / 6 + i * math.pi / 3), cy + r * math.sin(math.pi / 6 + i * math.pi / 3)) for i in range(6)]
            d.polygon(pts, outline=(255, 255, 255, 255), width=w)
    img = finish(img, size)
    return add_glow(img, 2, 0.6)


def noise_texture(size=128):
    return gray_alpha(tile_noise(size, 1.4, 21))


def rock_texture(size=64):
    """opaque grey stone with soft strata - tinted per spike (clay, stone, ice) at draw time."""
    n1 = tile_noise(size, 2.0, 501)
    n2 = tile_noise(size, 1.2, 502)
    y = np.linspace(0, 1, size, endpoint=False)[:, None] * np.ones((1, size))
    strata = 0.5 + 0.5 * np.sin(y * math.pi * 2 * 5 + n1 * 4)
    v = np.clip(0.52 + 0.3 * (n2 - 0.5) + 0.16 * strata + 0.1 * (n1 - 0.5), 0, 1)
    arr = np.zeros((size, size, 4), np.uint8)
    arr[..., :3] = (v * 255).astype(np.uint8)[..., None]
    arr[..., 3] = 255
    return Image.fromarray(arr, "RGBA")


def veins_texture(size=128):
    """thin branching glow veins (ridged noise) for molten / living-clay cracks."""
    n = tile_noise(size, 2.2, 601)
    m = tile_noise(size, 1.6, 602)
    ridge = 1 - np.abs(n * 2 - 1)
    a = np.clip((ridge - 0.86) / 0.14, 0, 1) ** 1.4 * np.clip(0.4 + m, 0, 1)
    return gray_alpha(a)


def wind_texture(size=64):
    img, ss = ss_canvas(size, 4)
    S = size * ss
    d = ImageDraw.Draw(img)
    for k in range(4):
        pts = []
        r0 = S * (0.22 + k * 0.06)
        for i in range(40):
            t = i / 39
            a = -math.pi * 0.2 + t * math.pi * 1.1
            rr = r0 * (1 + 0.3 * t)
            pts.append((S / 2 + rr * math.cos(a), S / 2 + rr * math.sin(a) * 0.55))
        d.line(pts, fill=(255, 255, 255, 230 - k * 45), width=int(ss * (2.2 - k * 0.4)), joint="curve")
    img = img.filter(ImageFilter.GaussianBlur(ss * 0.8))
    return finish(img, size)


# --------------------------------------------------------------------------- particles
def p_glow(size=32):
    return gray_alpha(radial(size, lambda r, x, y: np.clip(1 - r, 0, 1) ** 2.4))


def p_spark(size=32, thin=0.06):
    def f(r, x, y):
        ax = np.abs(x) / (size / 2)
        ay = np.abs(y) / (size / 2)
        s = np.exp(-ay / thin) * np.clip(1 - ax, 0, 1) ** 2 + np.exp(-ax / thin) * np.clip(1 - ay, 0, 1) ** 2
        return np.clip(s + np.exp(-(r / 0.18) ** 2), 0, 1)
    return gray_alpha(radial(size, f))


def p_ember(size=16):
    return gray_alpha(radial(size, lambda r, x, y: np.clip(np.exp(-(r / 0.35) ** 2) * 1.2, 0, 1)))


def p_smoke(size, seed):
    # soft, low-contrast puff: large particles stay smooth instead of showing blocky texels
    n = tile_noise(size, 1.3, seed)
    def f(r, x, y):
        a = np.clip(1 - r, 0, 1) ** 1.8 * (0.55 + 0.6 * n)
        return np.clip(a, 0, 1)
    return gray_alpha(radial(size, f))


def p_ring(size=32):
    return gray_alpha(radial(size, lambda r, x, y: np.exp(-((r - 0.78) / 0.09) ** 2)))


def p_petal(size, seed):
    img, ss = ss_canvas(size, 8)
    S = size * ss
    d = ImageDraw.Draw(img)
    g = random.Random(seed)
    cx, cy = S / 2, S / 2
    L = S * 0.42
    Wd = S * 0.22
    rot = g.uniform(0, math.tau)
    pts = []
    for i in range(60):
        t = i / 59 * math.tau
        x = math.cos(t) * L
        y = math.sin(t) * Wd * (1 - 0.35 * math.cos(t))
        # notch at tip
        if math.cos(t) > 0.93:
            x -= (math.cos(t) - 0.93) * L * 2.5 * (1 - abs(math.sin(t)) * 3)
        pts.append((cx + x * math.cos(rot) - y * math.sin(rot), cy + x * math.sin(rot) + y * math.cos(rot)))
    d.polygon(pts, fill=(255, 214, 228, 255))
    # inner tint
    d.line([(cx, cy), (cx + L * 0.7 * math.cos(rot), cy + L * 0.7 * math.sin(rot))], fill=(255, 170, 200, 255), width=ss)
    return finish(img, size)


def p_feather(size, seed):
    img, ss = ss_canvas(size, 8)
    S = size * ss
    d = ImageDraw.Draw(img)
    g = random.Random(seed)
    rot = g.uniform(-0.5, 0.5) + math.pi / 4
    L = S * 0.45
    cx, cy = S / 2, S / 2
    def tr(x, y):
        return (cx + x * math.cos(rot) - y * math.sin(rot), cy + x * math.sin(rot) + y * math.cos(rot))
    pts = []
    for i in range(41):
        t = i / 40
        x = -L + 2 * L * t
        w = S * 0.16 * math.sin(t * math.pi) ** 0.7
        pts.append(tr(x, -w))
    for i in range(40, -1, -1):
        t = i / 40
        x = -L + 2 * L * t
        w = S * 0.12 * math.sin(t * math.pi) ** 0.7
        pts.append(tr(x, w))
    d.polygon(pts, fill=(255, 255, 255, 255))
    d.line([tr(-L * 1.05, 0), tr(L, 0)], fill=(210, 220, 235, 255), width=ss)
    return finish(img, size)


def p_rune(size, seed):
    img, ss = ss_canvas(size, 8)
    S = size * ss
    d = ImageDraw.Draw(img)
    for s in glyph_strokes(seed, "rune"):
        pts = [(S * 0.15 + u * S * 0.7, S * 0.1 + v * S * 0.8) for (u, v) in s]
        d.line(pts, fill=(255, 255, 255, 255), width=int(ss * 1.6))
    img = finish(img, size)
    return add_glow(img, 1, 0.7)


def p_shard(size, seed):
    img, ss = ss_canvas(size, 8)
    S = size * ss
    d = ImageDraw.Draw(img)
    g = random.Random(seed)
    a = g.uniform(0, math.tau)
    L, Wd = S * 0.45, S * 0.14
    c = S / 2
    pts = [(c + L * math.cos(a), c + L * math.sin(a)), (c + Wd * math.cos(a + math.pi / 2), c + Wd * math.sin(a + math.pi / 2)),
           (c - L * 0.6 * math.cos(a), c - L * 0.6 * math.sin(a)), (c + Wd * math.cos(a - math.pi / 2), c + Wd * math.sin(a - math.pi / 2))]
    d.polygon(pts, fill=(235, 245, 255, 255))
    d.line([pts[0], pts[2]], fill=(255, 255, 255, 255), width=ss)
    return finish(img, size)


def p_flame(size, frame):
    n = tile_noise(64, 1.5, 40 + frame)
    n = np.array(Image.fromarray((n * 255).astype(np.uint8)).resize((size, size), Image.BICUBIC)).astype(np.float32) / 255
    y, x = np.mgrid[0:size, 0:size].astype(np.float32)
    cx = (size - 1) / 2
    yy = y / size  # 0 top
    widthp = 0.12 + 0.33 * yy ** 0.8
    dx = np.abs(x - cx) / size
    shape = np.clip(1 - dx / widthp, 0, 1) * np.clip((yy - 0.05 - frame * 0.03) * 3, 0, 1) * np.clip((1 - yy) * 4, 0, 1)
    a = shape * (0.5 + 0.8 * n)
    return gray_alpha(np.clip(a ** 1.2, 0, 1))


def p_slash(size=32):
    def f(r, x, y):
        ang = np.arctan2(y, x)
        band = np.exp(-((r - 0.75) / 0.08) ** 2)
        arc = np.clip(np.cos(ang + math.pi / 2), 0, 1) ** 2
        return np.clip(band * arc * 1.4, 0, 1)
    return gray_alpha(radial(size, f))


def write_particle_json(name, textures):
    p = os.path.join(ROOT, "particles", name + ".json")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w") as f:
        json.dump({"textures": [f"grailwar:{t}" for t in textures]}, f, indent=2)


def particles():
    def save(name, img):
        out(f"particle/{name}.png", img)
    save("glow", p_glow(32))
    write_particle_json("glow", ["glow"])
    save("spark_0", p_spark(32, 0.06))
    save("spark_1", p_spark(32, 0.03))
    write_particle_json("spark", ["spark_0", "spark_1"])
    save("ember", p_ember(16))
    write_particle_json("ember", ["ember"])
    for i in range(4):
        save(f"smoke_{i}", p_smoke(128, 70 + i))
    write_particle_json("smoke", [f"smoke_{i}" for i in range(4)])
    save("ring", p_ring(32))
    write_particle_json("ring", ["ring"])
    for i in range(3):
        save(f"petal_{i}", p_petal(16, 90 + i))
    write_particle_json("petal", [f"petal_{i}" for i in range(3)])
    for i in range(2):
        save(f"feather_{i}", p_feather(16, 110 + i))
    write_particle_json("feather", [f"feather_{i}" for i in range(2)])
    for i in range(8):
        save(f"rune_{i}", p_rune(16, 300 + i))
    write_particle_json("rune", [f"rune_{i}" for i in range(8)])
    for i in range(3):
        save(f"shard_{i}", p_shard(16, 130 + i))
    write_particle_json("shard", [f"shard_{i}" for i in range(3)])
    for i in range(4):
        save(f"flame_{i}", p_flame(16, i))
    write_particle_json("flame", [f"flame_{i}" for i in range(4)])
    save("wind", wind_texture(32))
    write_particle_json("wind", ["wind"])
    save("slash", p_slash(32))
    write_particle_json("slash", ["slash"])


def vfx():
    out("vfx/circle_summon.png", circle_summon(512))
    out("vfx/circle_caster.png", circle_caster(512))
    out("vfx/circle_rune.png", circle_rune(256))
    out("vfx/circle_blood.png", circle_blood(512))
    out("vfx/gate_ripple.png", gate_ripple(256))
    out("vfx/shockwave.png", shockwave(256))
    out("vfx/glow.png", soft_glow(128))
    out("vfx/flare.png", flare_star(128))
    out("vfx/beam.png", beam_texture(64, 256))
    out("vfx/slash.png", slash_texture(256, 64))
    out("vfx/hex.png", hex_texture(128))
    out("vfx/noise.png", noise_texture(128))
    out("vfx/wind.png", wind_texture(64))
    out("vfx/rock.png", rock_texture(64))
    out("vfx/veins.png", veins_texture(128))


if __name__ == "__main__":
    particles()
    vfx()
    print("fx textures generated")
