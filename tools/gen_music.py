"""Original background music for Grail War, composed and synthesised here and encoded to OGG with ffmpeg.

Every note is written below and every instrument is built from scratch: additive strings, choir, brass and organ,
plucked harp and pizzicato, music box and bells, timpani, taiko and cymbals, all in a stereo hall.

Run: python tools/gen_music.py [track ...]     (tracks: battle, night, ritual, carnival)
"""
import json
import os
import shutil
import subprocess
import sys
import tempfile
import wave

import numpy as np

SR = 44100
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "grailwar")
FFMPEG = shutil.which("ffmpeg") or r"C:\ffmpeg-8.0.1-full_build\bin\ffmpeg.exe"
rng = np.random.default_rng(1990)


def N(sec):
    return int(round(sec * SR))


def hz(midi):
    return 440.0 * 2 ** ((midi - 69) / 12)


def note(name):
    """'D4' / 'F#3' / 'Bb5' -> midi number."""
    names = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}
    n = names[name[0]]
    i = 1
    while i < len(name) and name[i] in "#b":
        n += 1 if name[i] == "#" else -1
        i += 1
    return n + 12 * (int(name[i:]) + 1)


# ============================================================================ spectral tools
def fft_filter(x, gain_fn):
    """static filter over the whole signal: gain_fn(freqs) -> gain."""
    n = len(x)
    nf = 1 << (n - 1).bit_length()
    spec = np.fft.rfft(x, nf)
    spec *= gain_fn(np.fft.rfftfreq(nf, 1 / SR))
    return np.fft.irfft(spec, nf)[:n]


def lowpass(x, fc, order=2):
    return fft_filter(x, lambda f: 1 / (1 + (f / fc) ** (2 * order)) ** 0.5)


def highpass(x, fc, order=2):
    return fft_filter(x, lambda f: 1 - 1 / (1 + (f / max(fc, 1)) ** (2 * order)) ** 0.5)


def bandpass(x, fc, bw):
    return fft_filter(x, lambda f: np.exp(-((f - fc) / bw) ** 2))


def adsr(n, a, d, s, r, sustain_until=None):
    """attack/decay/sustain/release envelope in seconds over n samples; release starts at sustain_until."""
    t = np.arange(n) / SR
    end = sustain_until if sustain_until is not None else n / SR - r
    e = np.where(t < a, t / max(a, 1e-4), s + (1 - s) * np.exp(-(t - a) / max(d, 1e-4)))
    rel = np.clip(1 - (t - end) / max(r, 1e-4), 0, 1)
    return e * np.where(t > end, rel, 1.0)


# ============================================================================ instruments
def additive(f0, sec, amp_of, vib_rate=5.5, vib_depth=0.0, vib_delay=0.25, cents=0.0, scoop=0.0, kmax=40):
    """sum of harmonics; amp_of(k, freq, t) gives each harmonic's amplitude (scalar or array over time)."""
    n = N(sec)
    t = np.arange(n) / SR
    f = f0 * 2 ** (cents / 1200)
    wobble = 1 + vib_depth * np.sin(2 * np.pi * vib_rate * t + rng.uniform(0, 6.28)) * np.clip((t - vib_delay) / 0.4, 0, 1)
    if scoop:
        wobble = wobble * (1 - scoop * np.exp(-t / 0.035))
    phase = 2 * np.pi * np.cumsum(f * wobble) / SR
    out = np.zeros(n)
    for k in range(1, min(kmax, int(15000 / f0)) + 1):
        a = amp_of(k, k * f0, t)
        if np.isscalar(a) and a < 1e-4:
            continue
        out += a * np.sin(k * phase + rng.uniform(0, 6.28))
    return out


def peaks(freq, table):
    return sum(g * np.exp(-((freq - fc) / bw) ** 2) for fc, bw, g in table)


VIOLIN_BODY = [(290, 120, 0.9), (500, 200, 0.5), (1100, 450, 0.7), (2900, 900, 0.55)]


def strings(f0, sec, vel=0.8, bright=1.0, legato=True, voices=4, spread=0.6):
    """a string section: several bows slightly apart in pitch and timing, with the body resonance of the instrument."""
    rel = 0.55 if legato else 0.08
    att = (0.28 if legato else 0.008) / (0.6 + vel)
    total = sec + rel
    left = np.zeros(N(total))
    right = np.zeros(N(total))
    cut = 2200 + 4500 * vel * bright

    def amp(k, freq, t):
        return (0.25 + peaks(freq, VIOLIN_BODY)) / k ** 0.85 * np.exp(-freq / cut)

    for v in range(voices):
        cents = (v - (voices - 1) / 2) * 5.5 + rng.uniform(-1.5, 1.5)
        x = additive(f0, total, amp, vib_rate=5.2 + rng.uniform(-0.4, 0.4), vib_depth=0.0035 if legato else 0.0, cents=cents)
        if legato:
            env = adsr(len(x), att, 0.6, 0.85, rel, sustain_until=sec)
        else:
            env = adsr(len(x), att, 0.09, 0.0, rel, sustain_until=min(sec, 0.12))
        x *= env
        pan = (v / max(voices - 1, 1) - 0.5) * spread
        left += x * np.cos((pan + 1) * np.pi / 4)
        right += x * np.sin((pan + 1) * np.pi / 4)
    bow = lowpass(highpass(rng.normal(0, 1, N(total)), 1500), 6000) * adsr(N(total), att, 0.3, 0.3, rel, sec) * 0.015
    return (left + bow) * vel / voices, (right + bow) * vel / voices


VOWELS = {
    "a": [(800, 110, 1.0), (1150, 130, 0.5), (2900, 180, 0.25), (3900, 250, 0.1)],
    "o": [(450, 90, 1.0), (800, 110, 0.55), (2830, 170, 0.1), (3800, 250, 0.05)],
    "u": [(350, 80, 1.0), (600, 100, 0.25), (2700, 170, 0.05)],
}


def choir(f0, sec, vowel="a", vel=0.7, voices=4):
    """a choir section: each voice's harmonics shaped by the vowel's formants, with vibrato and breath."""
    rel = 0.7
    total = sec + rel
    left = np.zeros(N(total))
    right = np.zeros(N(total))
    table = VOWELS[vowel]

    def amp(k, freq, t):
        return (0.03 + peaks(freq, table)) / k ** 0.4

    for v in range(voices):
        cents = (v - (voices - 1) / 2) * 8 + rng.uniform(-3, 3)
        x = additive(f0, total, amp, vib_rate=4.8 + rng.uniform(-0.5, 0.5), vib_depth=0.006, vib_delay=0.35, cents=cents)
        x *= adsr(len(x), 0.4, 0.8, 0.9, rel, sustain_until=sec)
        pan = (v / max(voices - 1, 1) - 0.5) * 0.8
        left += x * np.cos((pan + 1) * np.pi / 4)
        right += x * np.sin((pan + 1) * np.pi / 4)
    breath = bandpass(rng.normal(0, 1, N(total)), table[0][0], table[0][1] * 3) * adsr(N(total), 0.4, 0.8, 0.9, rel, sec) * 0.04
    return (left + breath) * vel / voices, (right + breath) * vel / voices


def brass(f0, sec, vel=0.8, stab=False):
    """horns: the tone brightens as the note speaks, with the little upward scoop of the lips."""
    rel = 0.12 if stab else 0.35
    total = sec + rel
    out = np.zeros(N(total))
    t = np.arange(N(total)) / SR
    peak_t = 0.05
    brightness = np.where(t < peak_t, t / peak_t, 0.55 + 0.45 * np.exp(-(t - peak_t) / (0.18 if stab else 0.5)))
    brightness *= 1.5 + 6 * vel

    def amp(k, freq, t_):
        return np.exp(-(k - 1) / np.maximum(brightness, 0.3)) / k ** 0.3 * np.exp(-freq / 7000)

    for v in range(3):
        x = additive(f0, total, amp, vib_rate=5.0, vib_depth=0.002, vib_delay=0.4, cents=(v - 1) * 4, scoop=0.025, kmax=30)
        out += x
    env = adsr(len(out), 0.03, 0.2 if stab else 0.6, 0.0 if stab else 0.8, rel, sustain_until=min(sec, 0.18) if stab else sec)
    return out * env * vel / 3


def organ(f0, sec, vel=0.7):
    """a pipe organ: the stops of the instrument as fixed harmonics, a soft chiff at the start."""
    stops = {0.5: 0.45, 1: 1.0, 2: 0.7, 3: 0.4, 4: 0.5, 6: 0.22, 8: 0.25}
    total = sec + 0.25
    n = N(total)
    t = np.arange(n) / SR
    out = np.zeros(n)
    for detune in (-2.5, 2.5):
        f = f0 * 2 ** (detune / 1200)
        for mult, a in stops.items():
            if f * mult > 14000:
                continue
            out += a * np.sin(2 * np.pi * f * mult * t + rng.uniform(0, 6.28))
    chiff = bandpass(rng.normal(0, 1, n), min(f0 * 4, 5000), f0) * np.exp(-t / 0.03) * 0.3
    env = adsr(n, 0.04, 0.2, 1.0, 0.25, sustain_until=sec)
    return (out / 4 + chiff) * env * vel


def karplus(f0, sec, decay=0.996, soft=0.5, vel=0.8):
    """a plucked string (harp, pizzicato) by the Karplus-Strong method."""
    n = N(sec)
    period = max(2, int(round(SR / f0)))
    buf = rng.uniform(-1, 1, period)
    for _ in range(2):
        buf = soft * buf + (1 - soft) * np.roll(buf, 1)
    out = np.zeros(n)
    for i in range(0, n, period):
        seg = buf[:min(period, n - i)]
        out[i:i + len(seg)] = seg
        buf = decay * 0.5 * (buf + np.roll(buf, 1))
    return out * vel * adsr(n, 0.002, 1.0, 1.0, 0.05)


def chime(f0, sec, ratios, decays, amps, vel=0.7, detune=0.0):
    n = N(sec)
    t = np.arange(n) / SR
    out = np.zeros(n)
    for r, d, a in zip(ratios, decays, amps):
        if f0 * r > 16000:
            continue
        f = f0 * r * (1 + rng.uniform(-detune, detune))
        out += a * np.sin(2 * np.pi * f * t + rng.uniform(0, 6.28)) * np.exp(-t / d)
    return out * vel * np.clip(t / 0.002, 0, 1)


def music_box(f0, sec, vel=0.6):
    """a comb tine plucked by a pin: the partials of a clamped steel bar (1, 6.27, 17.55) dying fast above the
    fundamental, the tick of the pin and the wooden box it sits in. (Pure sine bells read as a phone ringtone.)"""
    n = N(sec)
    t = np.arange(n) / SR
    out = np.zeros(n)
    for r, d, a in [(1, 1.1, 1.0), (6.267, 0.09, 0.45), (17.55, 0.025, 0.18)]:
        if f0 * r > 16000:
            continue
        out += a * np.sin(2 * np.pi * f0 * r * (1 + rng.uniform(-0.0008, 0.0008)) * t + rng.uniform(0, 6.28)) * np.exp(-t / d)
    tick = highpass(rng.normal(0, 1, n), 3500) * np.exp(-t / 0.0018) * 0.35
    x = out + tick
    box = bandpass(x, 420, 220) * 0.35 + bandpass(x, 1150, 450) * 0.2
    return (x + box) * vel * np.clip(t / 0.0006, 0, 1)


def celesta(f0, sec, vel=0.5):
    """steel bars struck by felt hammers over wooden resonators: a round fundamental, faint quick overtones, a soft thump."""
    n = N(sec)
    t = np.arange(n) / SR
    out = np.zeros(n)
    for r, d, a in [(1, 0.8, 1.0), (2.756, 0.12, 0.12), (5.404, 0.04, 0.05)]:
        if f0 * r > 16000:
            continue
        out += a * np.sin(2 * np.pi * f0 * r * t + rng.uniform(0, 6.28)) * np.exp(-t / d)
    felt = lowpass(rng.normal(0, 1, n), 900) * np.exp(-t / 0.008) * 0.3
    return (out + felt) * vel * np.clip(t / 0.003, 0, 1)


def tubular_bell(f0, sec, vel=0.7):
    return chime(f0, sec, [0.5, 1, 1.5, 2.0, 2.74, 3.76, 4.98], [3.5, 3.0, 2.2, 1.8, 1.2, 0.8, 0.5],
                 [0.3, 1, 0.5, 0.6, 0.35, 0.2, 0.1], vel, 0.001)


def timpani(f0, sec=2.0, vel=0.8):
    n = N(sec)
    t = np.arange(n) / SR
    f = f0 * (1 - 0.012 * np.exp(-t / 0.15))
    out = np.zeros(n)
    for r, d, a in zip([1, 1.504, 1.742, 2.0, 2.245, 2.494], [1.3, 0.9, 0.7, 0.6, 0.45, 0.35], [1, 0.5, 0.35, 0.3, 0.2, 0.12]):
        out += a * np.sin(2 * np.pi * np.cumsum(f * r) / SR) * np.exp(-t / d)
    mallet = lowpass(rng.normal(0, 1, n), 1400) * np.exp(-t / 0.018) * 0.6
    return np.tanh((out + mallet) * 1.4) * vel


def taiko(f0=72, sec=1.2, vel=0.9):
    n = N(sec)
    t = np.arange(n) / SR
    f = f0 * (1 + 0.6 * np.exp(-t / 0.03))
    boom = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / 0.35)
    skin = bandpass(rng.normal(0, 1, n), 380, 260) * np.exp(-t / 0.08) * 0.5
    slap = highpass(rng.normal(0, 1, n), 2000) * np.exp(-t / 0.006) * 0.25
    return np.tanh((boom + skin + slap) * 1.6) * vel


def snare(sec=0.4, vel=0.5):
    n = N(sec)
    t = np.arange(n) / SR
    rattle = bandpass(rng.normal(0, 1, n), 3500, 2500) * np.exp(-t / 0.11)
    tone = np.sin(2 * np.pi * 190 * t) * np.exp(-t / 0.045)
    return (rattle * 0.7 + tone * 0.6) * vel


def cymbal(sec=3.0, vel=0.5, reverse=False):
    n = N(sec)
    t = np.arange(n) / SR
    x = highpass(rng.normal(0, 1, n), 3500, 2)
    metal = sum(np.sin(2 * np.pi * f * t + rng.uniform(0, 6.28)) for f in rng.uniform(3000, 9000, 24)) / 24
    out = (x * 0.8 + metal * 0.6) * np.exp(-t / (sec / 3.2))
    out = out[::-1] if reverse else out
    return out * vel


# ============================================================================ the score
class Score:
    def __init__(self, sec):
        self.L = np.zeros(N(sec) + N(6))
        self.R = np.zeros(N(sec) + N(6))
        self.sec = sec

    def add(self, x, at, pan=0.0, gain=1.0):
        o = N(at)
        if o >= len(self.L):
            return
        if isinstance(x, tuple):
            l, r = x
        else:
            angle = (pan + 1) * np.pi / 4
            l, r = x * np.cos(angle), x * np.sin(angle)
        end = min(len(self.L), o + len(l))
        self.L[o:end] += l[:end - o] * gain
        self.R[o:end] += r[:end - o] * gain

    def render(self, wet=0.32, size=2.8):
        dry_l, dry_r = self.L, self.R
        wet_l = hall(dry_l, size, 0)
        wet_r = hall(dry_r, size, 1)
        l = dry_l * (1 - wet * 0.4) + wet_l * wet
        r = dry_r * (1 - wet * 0.4) + wet_r * wet
        # mastering EQ: clear some low-mid mud, then a presence and air shelf so the orchestra speaks
        def eq(f):
            return (1 - 0.3 * np.exp(-((f - 320) / 180) ** 2)) * (1 + 1.1 * f * f / (f * f + 2200 ** 2)) \
                * (1 - 1 / (1 + (f / 30) ** 4) ** 0.5)
        l, r = fft_filter(l, eq), fft_filter(r, eq)
        m = max(np.abs(l).max(), np.abs(r).max()) + 1e-9
        l, r = np.tanh(1.3 * l / m) / np.tanh(1.3), np.tanh(1.3 * r / m) / np.tanh(1.3)
        # trim to the written length plus the hall's tail, faded out
        keep = N(self.sec + 3.5)
        l, r = l[:keep], r[:keep]
        fade = np.ones(keep)
        fade[-N(2.5):] = np.linspace(1, 0, N(2.5)) ** 2
        # headroom: the Vorbis encoder overshoots on bright transients (cymbals, snares)
        return l * fade * 0.76, r * fade * 0.76


def hall(x, size, seed):
    """a concert hall: decorrelated noise tail per channel, the highs dying away before the lows."""
    r = np.random.default_rng(77 + seed)
    n = N(size)
    t = np.arange(n) / SR
    base = r.normal(0, 1, n)
    ir = lowpass(base, 900) * np.exp(-t / (size / 6.9)) + highpass(lowpass(base, 5000), 900) * np.exp(-t / (size / 11))
    ir = np.concatenate([np.zeros(N(0.025)), ir])
    ir[:N(0.025) + N(0.06)] *= np.linspace(0.2, 1, N(0.025) + N(0.06))
    ir /= np.sqrt(np.sum(ir ** 2)) + 1e-9
    L = len(x) + len(ir)
    nf = 1 << (L - 1).bit_length()
    y = np.fft.irfft(np.fft.rfft(x, nf) * np.fft.rfft(ir, nf), nf)[:len(x)]
    return y


def chord_notes(name):
    """'Dm3' -> midi triad rooted at octave 3; supports m, (major), 7, m7, dim, sus4."""
    root_txt = name[0] + (name[1] if len(name) > 1 and name[1] in "#b" else "")
    rest = name[len(root_txt):]
    octave = int(rest[-1])
    quality = rest[:-1]
    root = note(root_txt + str(octave))
    shape = {"m": [0, 3, 7], "": [0, 4, 7], "7": [0, 4, 7, 10], "m7": [0, 3, 7, 10], "dim": [0, 3, 6],
             "sus4": [0, 5, 7]}[quality]
    return [root + s for s in shape]


# ---------------------------------------------------------------------------- battle
def battle():
    """Clash of Heroic Spirits: D minor, 150 bpm. Timpani and taiko under a racing string ostinato, horn calls,
    and a choir carrying the heroic theme; a climax and a final blow."""
    beat = 60 / 150
    bar = beat * 4
    sections = ([("intro", None)] * 4 + [("A", c) for c in ["Dm", "Bb", "F", "C"] * 2]
                + [("B", c) for c in ["Dm", "Gm", "Bb", "A"] * 2] + [("A", c) for c in ["Dm", "Bb", "F", "C"] * 2]
                + [("bridge", c) for c in ["Gm", "Gm", "A", "A"]]
                + [("C", c) for c in ["Bb", "C", "Dm", "Dm", "Gm", "A", "Dm", "Dm"]]
                + [("B", c) for c in ["Dm", "Gm", "Bb", "A"] * 2]
                + [("C", c) for c in ["Bb", "C", "Dm", "Dm", "Gm", "A", "Dm", "Dm"]] + [("end", "Dm")] * 2)
    sc = Score(len(sections) * bar)
    theme_b = [("D5", 3), ("A4", 1), ("Bb4", 2), ("D5", 1), ("G5", 1), ("F5", 3), ("D5", 1), ("E5", 4),
               ("D5", 2), ("F5", 1), ("A5", 1), ("G5", 2), ("Bb5", 1), ("A5", 1), ("F5", 2), ("D5", 2), ("C#5", 2), ("E5", 2)]
    theme_c = [("F5", 2), ("D5", 1), ("F5", 1), ("G5", 2), ("E5", 1), ("G5", 1), ("A5", 4), ("A5", 2), ("G5", 1), ("F5", 1),
               ("G5", 2), ("Bb5", 2), ("A5", 3), ("G5", 1), ("F5", 2), ("E5", 1), ("C#5", 1), ("D5", 4)]
    section_start = {}
    for i, (sec, ch) in enumerate(sections):
        at = i * bar
        section_start.setdefault((sec, i - (i % 8 if sec in "ABC" else 0)), at)
        if sec == "intro":
            # timpani rolling up from nothing, low strings swelling under a horn call
            if i < 2:
                for k in range(16):
                    sc.add(timpani(hz(note("D2")), 1.2, 0.15 + 0.35 * (i * 16 + k) / 32), at + k * beat / 4, -0.3)
            if i == 0:
                sc.add(strings(hz(note("D2")), bar * 4, 0.7), at, gain=0.9)
                sc.add(strings(hz(note("D3")), bar * 4, 0.55), at, gain=0.7)
            if i == 2:
                for j, (n_, d) in enumerate([("D4", 1), ("A4", 1), ("D5", 2)]):
                    sc.add(brass(hz(note(n_)), d * beat, 0.8), at + sum(x[1] for x in [("D4", 1), ("A4", 1), ("D5", 2)][:j]) * beat, 0.2, 0.9)
                    sc.add(brass(hz(note(n_) - 12), d * beat, 0.7), at + sum(x[1] for x in [("D4", 1), ("A4", 1), ("D5", 2)][:j]) * beat, -0.2, 0.7)
            if i == 3:
                sc.add(brass(hz(note("C5")), bar * 0.9, 0.85), at, 0.2, 0.9)
                sc.add(brass(hz(note("A4")), bar * 0.9, 0.8), at, -0.2, 0.8)
                sc.add(cymbal(bar, 0.35, reverse=True), at, 0.0, 1.0)
            continue
        tones = chord_notes(ch + "3")
        root = tones[0]
        # contrabasses on the root
        sc.add(strings(hz(root - 12), bar * 0.98, 0.75, legato=True), at, -0.15, 0.85)
        # the racing ostinato
        if sec in ("A", "B", "C", "bridge"):
            pattern = [0, 0, 12, 0, 7, 0, 12, 10] if sec != "bridge" else [0, 0, 0, 0, 0, 0, 0, 0]
            for k in range(16):
                p = root + pattern[k % 8] + (0 if (tones[1] - root) == 3 or pattern[k % 8] != 10 else -1)
                acc = 1.0 if k % 4 == 0 else 0.7
                sc.add(strings(hz(p), beat / 4, 0.55 * acc, legato=False, voices=3), at + k * beat / 4, -0.35 if k % 2 else 0.35, 0.8)
        # drums
        if sec in ("A", "C", "bridge", "B"):
            hits = [0, 0.5, 2, 3.5] if sec != "bridge" else [0, 1, 2, 3, 3.5]
            for h in hits:
                sc.add(taiko(70, 1.0, 0.9 if h == 0 else 0.6), at + h * beat, -0.1, 0.9)
            for h in (1, 3):
                sc.add(snare(0.4, 0.35), at + h * beat, 0.25, 0.7)
            sc.add(timpani(hz(root - 12), 1.6, 0.6), at, 0.3, 0.8)
        if sec == "bridge" and i % 4 == 3:
            sc.add(cymbal(bar, 0.4, reverse=True), at, 0, 1)
            for k in range(8):
                sc.add(snare(0.3, 0.2 + 0.05 * k), at + 2 * beat + k * beat / 4, 0.2, 0.8)
        # horn stabs
        if sec == "A":
            for h in (0, 1.5):
                for j, p in enumerate(tones):
                    sc.add(brass(hz(p + 12), beat * 0.5, 0.75, stab=True), at + h * beat, (j - 1) * 0.3, 0.55)
        if sec == "C":
            for j, p in enumerate(tones):
                sc.add(brass(hz(p + 12), bar * 0.95, 0.8), at, (j - 1) * 0.3, 0.45)
        # the chord in the upper strings
        if sec in ("B", "C"):
            for j, p in enumerate(tones):
                sc.add(strings(hz(p + 12), bar * 0.98, 0.45), at, (j - 1) * 0.4, 0.6)
        if sec == "end":
            if sections[i - 1][0] != "end":
                for j, p in enumerate(chord_notes("Dm3") + [note("D2")]):
                    sc.add(brass(hz(p + 12), bar * 1.6, 0.9), at, (j - 1.5) * 0.3, 0.6)
                    sc.add(strings(hz(p + 12), bar * 1.8, 0.7), at, (j - 1.5) * 0.4, 0.7)
                sc.add(taiko(60, 2.5, 1.0), at, 0, 1.1)
                sc.add(timpani(hz(note("D2")), 3.0, 1.0), at, 0, 1.0)
                sc.add(cymbal(4.0, 0.6), at, 0, 1.0)
    # the themes, sung and played over their sections
    for i, (sec, ch) in enumerate(sections):
        if (sec in ("B", "C")) and (i == 0 or sections[i - 1][0] != sec):
            theme = theme_b if sec == "B" else theme_c
            t0 = i * bar
            for n_, d in theme:
                f = hz(note(n_))
                sc.add(choir(f, d * beat * 0.98, "a", 0.8), t0, 0.0, 0.75)
                sc.add(strings(f * (2 if sec == "C" else 1), d * beat * 0.98, 0.7, bright=1.2), t0, 0.15, 0.6)
                if sec == "C":
                    sc.add(brass(f / 2, d * beat * 0.98, 0.8), t0, -0.15, 0.55)
                t0 += d * beat
    return sc.render(0.3, 2.6)


# ---------------------------------------------------------------------------- night
def night():
    """Grail War Night: A minor, 72 bpm. A cold drone, harp turning over in the dark, a music box remembering
    something, a distant heartbeat on the timpani."""
    beat = 60 / 72
    bar = beat * 4
    prog = ["Am", "F", "Dm", "E", "Am", "F", "G", "E"]
    bars = 36
    sc = Score(bars * bar)
    sc.add(strings(hz(note("A1")), bars * bar, 0.55, bright=0.5), 0, -0.2, 0.7)
    sc.add(strings(hz(note("E2")), bars * bar, 0.45, bright=0.5), 0, 0.2, 0.55)
    motif = [("E5", 1), ("C5", 1), ("A4", 1), ("B4", 1), ("C5", 1), ("D5", 1), ("E5", 2),
             ("F5", 1), ("E5", 1), ("D5", 1), ("C5", 1), ("B4", 4),
             ("E5", 1), ("C5", 1), ("A4", 1), ("B4", 1), ("C5", 1), ("D5", 1), ("E5", 2),
             ("D5", 1), ("C5", 1), ("B4", 1), ("A4", 1), ("G#4", 4)]
    for i in range(bars):
        at = i * bar
        ch = prog[i % 8]
        tones = chord_notes(ch + "3")
        # the pad: strings in the quiet sections, a humming choir in the middle
        if 4 <= i < 32:
            for j, p in enumerate(tones):
                if 12 <= i < 24:
                    sc.add(choir(hz(p + 12), bar * 0.98, "u", 0.45), at, (j - 1) * 0.5, 0.55)
                else:
                    sc.add(strings(hz(p + 12), bar * 0.98, 0.35, bright=0.6), at, (j - 1) * 0.5, 0.5)
        # harp arpeggio
        if 2 <= i < 34:
            arp = [tones[0], tones[1], tones[2], tones[0] + 12, tones[2] + 12, tones[0] + 12, tones[2], tones[1]]
            for k, p in enumerate(arp):
                if i % 4 == 3 and k > 4:
                    continue
                sc.add(karplus(hz(p + 12), 2.4, 0.9975, 0.6, 0.5), at + k * beat / 2, 0.35 - 0.1 * (k % 3), 0.6)
        # a distant heartbeat
        if i % 2 == 0 and 4 <= i < 34:
            sc.add(timpani(hz(note("A1")), 1.6, 0.35), at, -0.4, 0.6)
            sc.add(timpani(hz(note("A1")), 1.6, 0.25), at + beat * 0.42, -0.4, 0.6)
    # the music box remembers
    for start in (8 * bar, 24 * bar):
        t0 = start
        for n_, d in motif:
            sc.add(music_box(hz(note(n_)), 2.5, 0.55), t0, 0.25, 0.75)
            t0 += d * beat
    sc.add(cymbal(bar * 2, 0.15, reverse=True), 30 * bar, 0, 1)
    return sc.render(0.42, 3.4)


# ---------------------------------------------------------------------------- ritual
def ritual():
    """The Summoning: E minor, 60 bpm. An organ in a dark chapel, a choir rising with it, bells marking each
    bar, until the circle answers in E major."""
    beat = 1.0
    bar = beat * 4
    prog = ["Em", "C", "Am", "B", "Em", "G", "C", "B7", "Em", "C", "Am", "B", "Em", "G", "Am", "B7",
            "C", "D", "Em", "Em", "Am", "B", "C", "B7", "E", "E"]
    sc = Score(len(prog) * bar)
    for i, ch in enumerate(prog):
        at = i * bar
        tones = chord_notes(ch + "3")
        swell = min(1.0, 0.45 + i * 0.03)
        for j, p in enumerate(tones):
            sc.add(organ(hz(p), bar * 0.99, 0.5 * swell), at, (j - 1.5) * 0.3, 0.7)
        sc.add(organ(hz(tones[0] - 12), bar * 0.99, 0.6 * swell), at, 0, 0.8)
        if i >= 8:
            for j, p in enumerate(tones[:3]):
                sc.add(choir(hz(p + 12), bar * 0.99, "a" if i >= 16 else "o", 0.55 * swell), at, (j - 1) * 0.6, 0.65)
        if i % 2 == 0 or i >= 8:
            sc.add(tubular_bell(hz(tones[0] + 12), 5.0, 0.45), at, 0.3, 0.6)
        if 20 <= i < 24:
            for k in range(16):
                sc.add(timpani(hz(note("B1")), 1.0, 0.15 + 0.5 * ((i - 20) * 16 + k) / 64), at + k * beat / 4, -0.3, 0.8)
        if i == 24:
            sc.add(timpani(hz(note("E2")), 3.0, 1.0), at, 0, 1.0)
            sc.add(cymbal(5.0, 0.55), at, 0, 1.0)
            for j, p in enumerate(chord_notes("E4")):
                sc.add(choir(hz(p), bar * 2, "a", 0.8), at, (j - 1) * 0.6, 0.8)
                sc.add(brass(hz(p - 12), bar * 2, 0.7), at, (j - 1) * 0.4, 0.5)
    return sc.render(0.5, 4.2)


# ---------------------------------------------------------------------------- carnival
def carnival():
    """The Moonlit Amusement Park: a music-box waltz in G minor, 168 bpm, a little out of tune, the way rides sound
    when they are turning with no one on them."""
    beat = 60 / 168
    bar = beat * 3
    prog = ["Gm", "D7", "Gm", "Cm", "Gm", "D7", "Gm", "Gm", "Eb", "Cm", "D7", "Gm", "Cm", "D7", "Gm", "Gm"]
    melody = [("D5", 1), ("Bb4", 1), ("G4", 1), ("A4", 1), ("F#4", 1), ("D4", 1), ("G4", 1), ("Bb4", 1), ("D5", 1),
              ("Eb5", 2), ("D5", 1), ("C5", 1), ("Bb4", 1), ("A4", 1), ("D5", 3), ("G4", 1), ("A4", 1), ("Bb4", 1), ("G4", 3),
              ("G5", 1), ("Eb5", 1), ("Bb4", 1), ("C5", 1), ("Eb5", 1), ("G5", 1), ("F#5", 1), ("A5", 1), ("D5", 1),
              ("G5", 2), ("D5", 1), ("Eb5", 1), ("C5", 1), ("G4", 1), ("Bb4", 1), ("A4", 1), ("F#4", 1), ("G4", 3)]
    loops = 5
    bars = len(prog) * loops
    sc = Score(bars * bar)
    for i in range(bars):
        at = i * bar
        ch = prog[i % len(prog)]
        tones = chord_notes(ch + "3")
        # oom: the pizzicato bass; pah-pah: the harp
        sc.add(karplus(hz(tones[0] - 12), 1.2, 0.993, 0.4, 0.8), at, -0.2, 0.8)
        for k in (1, 2):
            for p in tones[1:3] if len(tones) > 2 else tones:
                sc.add(karplus(hz(p + 12), 0.9, 0.994, 0.6, 0.4), at + k * beat, 0.2, 0.55)
        if i % len(prog) == 0 and i > 0:
            sc.add(cymbal(2.0, 0.12), at, 0.3, 0.8)
        if (i // len(prog)) in (2, 3):
            for j, p in enumerate(tones[:3]):
                sc.add(strings(hz(p + 12), bar * 0.98, 0.3, bright=0.7), at, (j - 1) * 0.5, 0.45)
    for lp in range(loops):
        t0 = lp * len(prog) * bar
        for n_, d in melody:
            f = hz(note(n_))
            sc.add(music_box(f * (1.002 if lp % 2 else 0.998), 2.2, 0.6), t0, 0.15, 0.8)
            if lp >= 1:
                sc.add(celesta(f * 2, 1.4, 0.3), t0, -0.25, 0.6)
            if lp == 3:
                sc.add(choir(f / 2, d * beat * 0.95, "u", 0.35), t0, 0, 0.5)
            t0 += d * beat
    return sc.render(0.4, 3.0)


TRACKS = {"battle": battle, "night": night, "ritual": ritual, "carnival": carnival}


def write(name, lr):
    l, r = lr
    tmp = tempfile.mkdtemp()
    wav = os.path.join(tmp, name + ".wav")
    pcm = (np.clip(np.stack([l, r], axis=1), -1, 1) * 32767).astype(np.int16)
    with wave.open(wav, "wb") as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    out = os.path.join(ROOT, "sounds", "music", name + ".ogg")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    subprocess.run([FFMPEG, "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "3.5", out], check=True)
    shutil.rmtree(tmp, ignore_errors=True)
    print(f"music/{name}: {len(l) / SR:.1f}s, {os.path.getsize(out) / 1e6:.2f} MB")


def main(only):
    path = os.path.join(ROOT, "sounds.json")
    manifest = json.load(open(path, encoding="utf-8"))
    for name, fn in TRACKS.items():
        if only and name not in only:
            continue
        write(name, fn())
        manifest["music." + name] = {"sounds": [{"name": "grailwar:music/" + name, "stream": True}]}
    with open(path, "w", encoding="utf-8") as f:
        json.dump(manifest, f, indent=1)


if __name__ == "__main__":
    main(sys.argv[1:])
