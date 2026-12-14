"""Procedural sound design for Grail War: every sound is synthesised here (numpy) and encoded to OGG with ffmpeg.

Run: python tools/gen_sounds.py      (needs ffmpeg with libvorbis; path below or on PATH)
"""
import json
import os
import shutil
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "grailwar")
SND = os.path.join(ROOT, "sounds")
FFMPEG = shutil.which("ffmpeg") or r"C:\ffmpeg-8.0.1-full_build\bin\ffmpeg.exe"
rng = np.random.default_rng(2024)


# ============================================================================ primitives
def N(sec):
    return int(sec * SR)


def tt(sec):
    return np.arange(N(sec)) / SR


def white(sec):
    return rng.uniform(-1, 1, N(sec))


def colored(sec, power=1.0):
    """1/f^power noise (power 1 = pink, 2 = brown)."""
    n = N(sec)
    spec = np.fft.rfft(rng.normal(0, 1, n))
    f = np.fft.rfftfreq(n, 1 / SR)
    f[0] = 1
    spec /= f ** (power / 2)
    x = np.fft.irfft(spec, n)
    return x / (np.abs(x).max() + 1e-9)


def env_exp(sec, decay, attack=0.002):
    t = tt(sec)
    a = np.clip(t / max(attack, 1e-4), 0, 1)
    return a * np.exp(-t / decay)


def env_ad(sec, attack, release, shape=2.0):
    t = tt(sec)
    up = np.clip(t / max(attack, 1e-4), 0, 1) ** 0.6
    down = np.clip((sec - t) / max(release, 1e-4), 0, 1) ** shape
    return up * down


def curve(sec, pts):
    """piecewise-linear control curve from [(time, value)]."""
    t = tt(sec)
    xs, ys = zip(*pts)
    return np.interp(t, xs, ys)


def osc(freq, shape="sine", phase0=0.0):
    ph = np.cumsum(2 * np.pi * np.asarray(freq) / SR) + phase0
    if shape == "sine":
        return np.sin(ph)
    p = (ph / (2 * np.pi)) % 1.0
    if shape == "saw":
        return 2 * p - 1
    if shape == "square":
        return np.where(p < 0.5, 1.0, -1.0)
    if shape == "tri":
        return 4 * np.abs(p - 0.5) - 1
    raise ValueError(shape)


def fm(fc, ratio, index, sec):
    """two-operator FM; index may be an array."""
    t = tt(sec)
    fcv = np.broadcast_to(np.asarray(fc, dtype=float), t.shape)
    mod = np.sin(np.cumsum(2 * np.pi * fcv * ratio / SR))
    return np.sin(np.cumsum(2 * np.pi * fcv / SR) + np.asarray(index) * mod)


def stft_filter(x, gain_fn, nfft=1024):
    """time-varying spectral filter. gain_fn(freqs, time_sec) -> gain array for one frame."""
    hop = nfft // 4
    win = np.hanning(nfft)
    pad = np.concatenate([np.zeros(nfft), x, np.zeros(nfft)])
    out = np.zeros_like(pad)
    norm = np.zeros_like(pad)
    freqs = np.fft.rfftfreq(nfft, 1 / SR)
    for start in range(0, len(pad) - nfft, hop):
        seg = pad[start:start + nfft] * win
        tc = (start + nfft / 2 - nfft) / SR
        spec = np.fft.rfft(seg) * gain_fn(freqs, tc)
        out[start:start + nfft] += np.fft.irfft(spec, nfft) * win
        norm[start:start + nfft] += win ** 2
    out = out / np.maximum(norm, 1e-6)
    return out[nfft:nfft + len(x)]


def bandpass(x, fc, bw):
    """fc, bw: numbers or functions of time."""
    fcf = fc if callable(fc) else (lambda t: fc)
    bwf = bw if callable(bw) else (lambda t: bw)
    return stft_filter(x, lambda f, t: np.exp(-((f - fcf(t)) / max(bwf(t), 1.0)) ** 2))


def lowpass(x, fc, order=4):
    fcf = fc if callable(fc) else (lambda t: fc)
    return stft_filter(x, lambda f, t: 1 / (1 + (f / max(fcf(t), 1.0)) ** order))


def highpass(x, fc, order=4):
    fcf = fc if callable(fc) else (lambda t: fc)
    return stft_filter(x, lambda f, t: 1 - 1 / (1 + (f / max(fcf(t), 1.0)) ** order))


def fn_curve(pts):
    xs, ys = zip(*pts)
    return lambda t: float(np.interp(t, xs, ys))


def fit(x, sec):
    n = N(sec)
    if len(x) >= n:
        return x[:n]
    return np.concatenate([x, np.zeros(n - len(x))])


def mix(sec, *parts):
    out = np.zeros(N(sec))
    for p, g, *off in parts:
        o = N(off[0]) if off else 0
        p = np.asarray(p) * g
        end = min(len(out), o + len(p))
        out[o:end] += p[:end - o]
    return out


def reverb(x, size=1.2, wet=0.3, damp=3000, pre=0.012):
    """noise-tail reverb with frequency-dependent decay (highs die first, like a real hall)."""
    n = N(size)
    tau = size / 6.0
    t = np.arange(n) / SR
    base = rng.normal(0, 1, n)
    ir = lowpass(base, 700, 2) * np.exp(-t / tau)         + bandpass(base, 1800, 1400) * np.exp(-t / (tau * 0.55)) * 0.7         + highpass(base, damp, 2) * np.exp(-t / (tau * 0.22)) * 0.35
    ir = np.concatenate([np.zeros(N(pre)), ir])
    ir /= np.sqrt(np.sum(ir ** 2)) + 1e-9
    x = fade(x, 0.0005, 0.03)
    L = len(x) + len(ir)
    nf = 1 << (L - 1).bit_length()
    y = np.fft.irfft(np.fft.rfft(x, nf) * np.fft.rfft(ir, nf), nf)[:len(x) + len(ir) - 1]
    dry = np.concatenate([x, np.zeros(len(y) - len(x))])
    return dry * (1 - wet * 0.5) + y * wet


def drive(x, k=2.0):
    return np.tanh(x * k) / np.tanh(k)


def fade(x, fin=0.003, fout=0.05):
    n = len(x)
    a, b = N(fin), N(fout)
    e = np.ones(n)
    if a:
        e[:a] = np.linspace(0, 1, a)
    if b:
        e[-b:] *= np.linspace(1, 0, b)
    return x * e


def master(x, peak=0.89):
    x = x - np.mean(x)
    m = np.abs(x).max() + 1e-9
    # trim the inaudible tail (below -54 dB of peak, smoothed over 20 ms)
    env = np.convolve(np.abs(x), np.ones(N(0.02)) / N(0.02), mode="same")
    loud = np.nonzero(env > m * 0.002)[0]
    if len(loud):
        x = x[:min(len(x), loud[-1] + N(0.05))]
    x = fade(x, 0.003, 0.08)
    return x / m * peak


def partials(sec, freqs, amps, decays, detune=0.0):
    out = np.zeros(N(sec))
    for f, a, d in zip(freqs, amps, decays):
        f2 = f * (1 + rng.uniform(-detune, detune))
        out += a * np.sin(2 * np.pi * f2 * tt(sec) + rng.uniform(0, 6.28)) * env_exp(sec, d, 0.0008)
    return out


def formant_voice(sec, f0, vowel="a", vib=5.0, vib_depth=0.012, breath=0.08):
    forms = {"a": [(700, 110, 1.0), (1220, 120, 0.5), (2600, 160, 0.25)],
             "o": [(450, 90, 1.0), (800, 100, 0.45), (2830, 150, 0.12)],
             "u": [(325, 80, 1.0), (700, 90, 0.3), (2530, 140, 0.08)],
             "e": [(530, 90, 1.0), (1840, 120, 0.4), (2480, 150, 0.2)]}[vowel]
    t = tt(sec)
    f = f0 * (1 + vib_depth * np.sin(2 * np.pi * vib * t + rng.uniform(0, 6)))
    src = osc(f, "saw") + breath * white(sec)
    out = np.zeros_like(src)
    for fc, bw, g in forms:
        out += g * bandpass(src, fc, bw)
    return out


# ============================================================================ building blocks
def swoosh(sec, f0, f1, f2, bw=900, peak=0.45, power=0.6):
    """air swish: band of noise sweeping f0 -> f1 (at peak) -> f2."""
    x = colored(sec, power)
    fcf = fn_curve([(0, f0), (sec * peak, f1), (sec, f2)])
    y = bandpass(x, fcf, lambda t: bw * (0.6 + 0.8 * fcf(t) / max(f1, 1)))
    e = curve(sec, [(0, 0), (sec * peak, 1), (sec, 0)]) ** 1.6
    return y * e


def thump(sec, f0, f1, decay, click=0.3):
    f = curve(sec, [(0, f0), (min(0.08, sec), f1), (sec, f1 * 0.85)])
    body = osc(f) * env_exp(sec, decay, 0.001)
    c = highpass(white(0.02), 2000) * env_exp(0.02, 0.004)
    return body + click * fit(c, sec)


def explosion(sec, low=60, bright=3000, decay=0.6):
    n = colored(sec, 1.6)
    y = lowpass(n, fn_curve([(0, bright), (0.12, bright * 0.3), (0.5, 400), (sec, 150)]), 3)
    body = drive(y * env_exp(sec, decay, 0.003) * 2.5, 1.6)
    sub = thump(sec, low * 2.2, low, decay * 0.8, click=0.15)
    return body + 1.1 * sub


def metal(sec, base, n=9, inharm=1.0, decay=0.6, bright=1.0):
    ratios = [1.0, 2.76, 5.40, 8.93, 13.34, 18.64, 3.7, 6.1, 11.2][:n]
    fr = [base * (1 + (r - 1) * inharm) for r in ratios]
    am = [1.0 / (1 + i * 0.6) * (bright if i > 2 else 1) for i in range(len(fr))]
    de = [decay / (1 + i * 0.35) for i in range(len(fr))]
    return partials(sec, fr, am, de, detune=0.004)


def sparkle(sec, count, f_lo, f_hi, rise=0.0, decay=0.15):
    out = np.zeros(N(sec))
    for _ in range(count):
        st = rng.uniform(0, sec * 0.85)
        f = rng.uniform(f_lo, f_hi) * (1 + rise * st / sec)
        L = min(sec - st, decay * 4)
        g = partials(L, [f, f * 2.01], [1, 0.3], [decay, decay * 0.5]) * rng.uniform(0.3, 1.0)
        o = N(st)
        out[o:o + len(g)] += g[:len(out) - o]
    return out


def crackle(sec, rate, decay=0.004, hp=1500):
    out = np.zeros(N(sec))
    k = int(rate * sec)
    for _ in range(k):
        o = rng.integers(0, len(out) - 400)
        L = 400
        out[o:o + L] += rng.uniform(-1, 1, L) * np.exp(-np.arange(L) / SR / decay) * rng.uniform(0.2, 1)
    return highpass(out, hp)


def chord(sec, freqs, shape="saw", detune=0.006, lp=2500):
    out = np.zeros(N(sec))
    for f in freqs:
        for d in (-detune, 0, detune):
            out += osc(np.full(N(sec), f * (1 + d)), shape, rng.uniform(0, 6))
    return lowpass(out, lp, 2)


# ============================================================================ sound designs
def s_chant():
    sec = 3.6
    voices = sum(formant_voice(sec, f, v) for f, v in ((146.8, "o"), (220.0, "a"), (174.6, "u"), (293.7, "a")))
    pad = chord(sec, [73.4, 110, 146.8], "saw", lp=900) * 0.25
    shimmer = sparkle(sec, 26, 1800, 4200, rise=0.3, decay=0.25) * 0.06
    x = (voices * 0.5 + pad) * env_ad(sec, 1.1, 1.3) + shimmer
    return reverb(x, 2.4, 0.55)


def s_summon_burst():
    sec = 3.4
    boom = explosion(sec, 42, 2600, 0.9)
    rise = swoosh(0.9, 300, 4000, 6000, bw=1500, peak=0.95)
    chime = metal(sec, 880, inharm=0.2, decay=1.6) * 0.25 + metal(sec, 1318, inharm=0.2, decay=1.4) * 0.18
    choir = sum(formant_voice(2.6, f, "a") for f in (261.6, 329.6, 392.0)) * env_ad(2.6, 0.08, 2.0) * 0.18
    return reverb(mix(sec, (rise, 0.5), (boom, 1.0, 0.85), (chime, 1.0, 0.85), (choir, 1.0, 0.85)), 2.8, 0.45)


def s_chalk():
    sec = 1.1
    x = white(sec)
    am = np.clip(np.sin(2 * np.pi * 13 * tt(sec) + 2 * np.sin(2 * np.pi * 3 * tt(sec))), 0, 1) ** 0.5
    y = bandpass(x, fn_curve([(0, 3000), (sec, 4200)]), 1600) * am * env_ad(sec, 0.05, 0.25)
    return y + crackle(sec, 120, 0.002, 2500) * 0.3


def s_seal():
    sec = 1.8
    w = swoosh(0.5, 400, 3000, 5000, bw=1400, peak=0.9)
    ring = metal(sec, 660, inharm=0.35, decay=0.9) * 0.4
    low = thump(sec, 120, 45, 0.5) * 0.8
    burn = bandpass(white(sec), 1400, 600) * env_exp(sec, 0.4) * 0.3
    return reverb(mix(sec, (w, 0.6), (ring, 1.0, 0.45), (low, 1.0, 0.45), (burn, 1.0, 0.45)), 1.6, 0.4)


def s_materialize():
    sec = 1.6
    sp = sparkle(sec, 60, 900, 2600, rise=1.5, decay=0.12)
    w = swoosh(sec, 200, 1800, 3500, bw=1200, peak=0.85, power=1.0) * 0.6
    tone = osc(curve(sec, [(0, 220), (sec, 660)])) * env_ad(sec, 0.6, 0.4) * 0.2
    return reverb(sp * 0.5 + w + tone, 1.4, 0.4)


def s_dematerialize():
    sec = 1.3
    sp = sparkle(sec, 50, 1500, 3800, rise=-0.6, decay=0.1)
    w = swoosh(sec, 3000, 1400, 300, bw=1000, peak=0.2, power=1.0) * 0.6
    return reverb(sp * 0.5 + w, 1.2, 0.4)


def s_np_charge():
    sec = 3.2
    f = curve(sec, [(0, 41), (sec, 82)])
    bass = osc(f, "saw") + 0.6 * osc(f * 1.5, "saw")
    bass = lowpass(bass, fn_curve([(0, 150), (sec, 2400)]), 2)
    hum = bandpass(colored(sec, 1.0), fn_curve([(0, 300), (sec, 2200)]), 400) * 0.6
    cr = crackle(sec, 40, 0.003) * curve(sec, [(0, 0.1), (sec, 1.0)]) * 0.4
    return reverb((bass * 0.6 + hum) * env_ad(sec, 2.6, 0.2) + cr, 1.5, 0.3)


def s_beam():
    sec = 3.0
    roar = lowpass(colored(sec, 0.8), fn_curve([(0, 5000), (sec, 1800)]))
    drone = osc(np.full(N(sec), 55), "saw") + osc(np.full(N(sec), 82.5), "saw") * 0.6
    drone = lowpass(drone, 700, 2)
    buzz = fm(220, 1.5, 2.5, sec) * 0.15
    x = (roar + drone * 0.5 + buzz) * env_ad(sec, 0.15, 1.2)
    return reverb(drive(x, 1.4), 2.0, 0.3)


def s_holy():
    sec = 3.4
    choir = sum(formant_voice(sec, f, v, breath=0.05) for f, v in ((261.6, "a"), (329.6, "o"), (392.0, "a"), (523.3, "e")))
    bells = metal(sec, 1046, inharm=0.12, decay=2.0) * 0.12 + metal(sec, 1568, inharm=0.12, decay=1.6) * 0.08
    return reverb(choir * env_ad(sec, 0.7, 1.4) * 0.45 + bells, 3.0, 0.6)


def s_swing(v):
    sec = 0.38
    p = [(500, 2600, 900), (420, 2300, 800), (560, 3000, 1100)][v]
    return swoosh(sec, *p, bw=1000, peak=0.45)


def s_heavy(v):
    sec = 0.7
    p = [(150, 1100, 250), (120, 900, 200)][v]
    y = swoosh(sec, *p, bw=600, peak=0.5, power=1.2)
    return y + lowpass(y, 300) * 1.5


def s_clang(v):
    sec = 0.9
    base = [740, 620, 880][v]
    ring = metal(sec, base, inharm=1.0, decay=0.45, bright=1.2)
    tr = highpass(white(0.03), 3000) * env_exp(0.03, 0.006)
    return reverb(ring + 0.8 * fit(tr, sec), 0.8, 0.25)


def s_sheath():
    sec = 0.7
    slide = bandpass(white(sec), fn_curve([(0, 2500), (sec, 5000)]), 700) * env_ad(sec, 0.05, 0.15) * 0.6
    res = metal(sec, 1900, inharm=0.6, decay=0.3) * curve(sec, [(0, 0.3), (sec * 0.8, 1), (sec, 0)]) * 0.3
    click = fit(thump(0.08, 900, 400, 0.02, 0.5), sec)
    return slide + res + np.roll(click, N(0.6)) * 0.7


def s_shing():
    sec = 1.1
    ring = metal(sec, 2200, inharm=0.8, decay=0.6, bright=1.3)
    sw = swoosh(0.25, 3000, 7000, 8000, bw=2000, peak=0.6) * 0.5
    return reverb(mix(sec, (sw, 1.0), (ring, 0.8, 0.05)), 1.2, 0.3)


def s_wind():
    sec = 1.4
    x = colored(sec, 1.0)
    y = lowpass(x, fn_curve([(0, 300), (0.25, 3500), (sec, 500)]), 2)
    y += bandpass(x, fn_curve([(0, 600), (0.3, 1800), (sec, 700)]), 300) * 1.5
    return y * env_ad(sec, 0.12, 1.0)


def s_thrust(v):
    sec = 0.32
    sw = swoosh(sec, 900, [4200, 3600][v], 1500, bw=1500, peak=0.35, power=0.4)
    stab = fit(thump(0.1, 400, 150, 0.03, 0.8), sec)
    return sw + np.roll(stab, N(0.11)) * 0.5


def s_curse():
    sec = 2.4
    cluster = chord(sec, [55, 58.3, 82.4, 87.3], "saw", lp=500) * env_ad(sec, 0.3, 1.2) * 0.5
    rev = (swoosh(1.0, 800, 6000, 6500, bw=2500, peak=0.98, power=0.3)) * 0.6
    hb = fit(thump(0.4, 90, 40, 0.12) + np.roll(fit(thump(0.4, 80, 38, 0.12), 0.4), N(0.18)) * 0.7, sec)
    whisper = formant_voice(sec, 98, "u", breath=0.9) * env_ad(sec, 0.5, 1.0) * 0.3
    return reverb(mix(sec, (rev, 1.0), (cluster, 1.0, 0.8), (np.roll(hb, N(0.95)), 1.0), (whisper, 1.0, 0.6)), 2.2, 0.45)


def s_gate_open():
    """the Gate of Babylon opening: the air ripples like a golden water surface and treasure glints in it.
    (No regular flutter on a bell chord: that is how a telephone rings.)"""
    sec = 1.5
    wander = np.interp(tt(sec), np.linspace(0, sec, 12), rng.uniform(0.5, 1.0, 12))
    ripple = bandpass(colored(sec, 0.5), fn_curve([(0, 700), (sec * 0.6, 2600), (sec, 3400)]), 1100) * env_ad(sec, 0.12, 1.1) * wander
    swell = lowpass(colored(sec, 1.5), 400) * env_ad(sec, 0.25, 1.0) * 0.6
    glints = sparkle(sec, 36, 2400, 7000, rise=0.4, decay=0.12) * 0.35
    ring = metal(sec, 690, inharm=1.0, decay=0.5, bright=0.6) * env_ad(sec, 0.05, 1.2) * 0.12
    return reverb(ripple * 0.7 + swell + glints + ring, 1.6, 0.4)


def s_gate_fire(v):
    sec = 0.6
    f = curve(sec, [(0, [2600, 2200][v]), (sec, 900)])
    zing = osc(f) * env_exp(sec, 0.15) * 0.35 + fm(f, 2.01, 1.5, sec) * env_exp(sec, 0.1) * 0.2
    sw = swoosh(sec, 1500, 6000, 1200, bw=2000, peak=0.12, power=0.5)
    return sw + zing


def s_chain():
    sec = 0.9
    out = np.zeros(N(sec))
    tcur = 0.0
    while tcur < sec * 0.8:
        g = metal(0.12, rng.uniform(1800, 3400), n=6, inharm=1.0, decay=0.04) * rng.uniform(0.4, 1)
        o = N(tcur)
        out[o:o + len(g)] += g[:len(out) - o]
        tcur += rng.uniform(0.015, 0.06)
    return out + bandpass(white(sec), 3000, 1500) * env_exp(sec, 0.3) * 0.2


def s_rupture():
    sec = 2.2
    tear = bandpass(white(sec), fn_curve([(0, 300), (0.6, 2500), (sec, 800)]), 600) * env_ad(sec, 0.05, 1.4)
    cr = lowpass(crackle(sec, 160, 0.005, 500), 5000) * env_exp(sec, 0.7)
    low = thump(sec, 70, 30, 0.8)
    return reverb(drive(tear + cr * 0.8 + low * 0.8, 1.6), 1.6, 0.3)


def s_petrify():
    sec = 1.6
    grind = lowpass(white(sec), 900) * (0.5 + 0.5 * np.abs(np.sin(2 * np.pi * 9 * tt(sec)))) * env_ad(sec, 0.2, 0.6)
    cr = lowpass(crackle(sec, 220, 0.003, 900), 6000) * curve(sec, [(0, 0.2), (0.6, 1), (sec, 0)])
    tone = osc(curve(sec, [(0, 600), (sec, 200)])) * env_exp(sec, 0.5) * 0.15
    return reverb(grind * 0.8 + cr * 0.6 + tone, 1.2, 0.3)


def s_wings():
    sec = 1.1
    out = np.zeros(N(sec))
    for i, st in enumerate((0.0, 0.36, 0.72)):
        f = swoosh(0.34, 120, 700, 160, bw=350, peak=0.55, power=1.3) * (1 - i * 0.15)
        o = N(st)
        out[o:o + len(f)] += f[:len(out) - o]
    return out * 1.4


def s_dive():
    sec = 2.2
    x = colored(sec, 0.9)
    y = bandpass(x, fn_curve([(0, 1200), (1.6, 3800), (sec, 800)]), lambda t: 1800)
    whistle = osc(curve(sec, [(0, 1400), (1.6, 900), (sec, 500)])) * 0.06
    return (y + whistle) * env_ad(sec, 1.4, 0.5)


def s_cast():
    sec = 0.9
    sw = swoosh(sec, 400, 2200, 3000, bw=900, peak=0.4, power=0.8) * 0.6
    tone = (osc(curve(sec, [(0, 440), (sec, 880)])) + 0.5 * osc(curve(sec, [(0, 662), (sec, 1324)]))) * env_ad(sec, 0.1, 0.6) * 0.3
    return reverb(sw + tone + sparkle(sec, 14, 2000, 4000, decay=0.08) * 0.3, 1.2, 0.4)


def s_bolt(v):
    sec = 0.55
    f = curve(sec, [(0, [1900, 1600][v]), (sec, 300)])
    z = fm(f, 0.5, curve(sec, [(0, 6), (sec, 1)]), sec) * env_exp(sec, 0.18)
    return z + swoosh(sec, 1000, 3000, 500, bw=1000, peak=0.2) * 0.4


def s_laser():
    sec = 1.6
    buzz = fm(330, 2.0, 3 + 1.5 * np.sin(2 * np.pi * 7 * tt(sec)), sec) * 0.4
    hiss = bandpass(white(sec), 4000, 1500) * 0.3
    sub = osc(np.full(N(sec), 82.5), "saw")
    return (buzz + hiss + lowpass(sub, 300) * 0.4) * env_ad(sec, 0.04, 0.4)


def s_teleport():
    sec = 0.9
    f = curve(sec, [(0, 300), (0.25, 1800), (sec, 200)])
    ph = osc(f, "saw")
    y = stft_filter(ph, lambda fr, t: 0.5 + 0.5 * np.cos(fr / (300 + 2500 * t) * 6.28))
    return reverb(y * env_ad(sec, 0.08, 0.5) * 0.6 + sparkle(sec, 20, 2500, 5000, decay=0.06) * 0.4, 1.2, 0.4)


def s_shatter():
    sec = 1.3
    burst = highpass(white(sec), 2500) * env_exp(sec, 0.06)
    tinkle = sparkle(sec, 70, 2500, 7500, rise=-0.2, decay=0.05)
    return reverb(burst * 0.8 + tinkle * 0.6, 1.2, 0.35)


def s_rune():
    sec = 1.2
    bell = partials(sec, [587, 880, 1174, 1761], [1, 0.5, 0.35, 0.2], [0.8, 0.6, 0.4, 0.3], detune=0.003)
    chorus = partials(sec, [589, 883], [0.5, 0.3], [0.8, 0.6])
    return reverb(bell + chorus, 1.6, 0.5)


def s_roar():
    sec = 2.2
    f0 = curve(sec, [(0, 70), (0.3, 95), (1.4, 85), (sec, 60)])
    src = osc(f0, "saw") + 0.7 * osc(f0 * 1.01, "saw") + 0.5 * colored(sec, 0.5)
    growl = 0.6 + 0.4 * np.sin(2 * np.pi * 31 * tt(sec))
    out = np.zeros(N(sec))
    for fc, bw, g in ((600, 150, 1.0), (1000, 200, 0.6), (2400, 400, 0.3)):
        out += g * bandpass(src, fc, bw)
    x = drive(out * growl * env_ad(sec, 0.15, 0.8) * 2.5, 2.2)
    return reverb(x + lowpass(src, 200) * env_ad(sec, 0.2, 0.8) * 0.5, 1.8, 0.35)


def s_barrier():
    """a barrier rising: a soft hum lifting under a glassy rush of air and glints (no wavering pure-tone chord)."""
    sec = 1.6
    hum = lowpass(osc(curve(sec, [(0, 110), (0.4, 220), (sec, 220)]), "saw"), 900, 2) * env_ad(sec, 0.25, 1.0) * 0.3
    air = bandpass(colored(sec, 0.6), fn_curve([(0, 1500), (sec, 3200)]), 900) * env_ad(sec, 0.2, 1.0) * 0.4
    shim = sparkle(sec, 30, 1800, 4200, rise=0.5, decay=0.2) * 0.3
    return reverb(hum + air + shim, 1.8, 0.45)


def s_whoosh(v):
    sec = 0.5
    p = [(300, 1600, 500), (250, 1300, 400)][v]
    return swoosh(sec, *p, bw=800, peak=0.5, power=1.0)


def karplus(sec, f, decay=0.995, soft=0.5):
    """plucked string (Karplus-Strong)."""
    n = N(sec)
    p = max(2, int(SR / f))
    buf = rng.uniform(-1, 1, p)
    for _ in range(2):
        buf = soft * buf + (1 - soft) * np.roll(buf, 1)
    out = np.zeros(n)
    for i in range(n):
        j = i % p
        v = buf[j]
        out[i] = v
        buf[j] = decay * 0.5 * (v + buf[j - 1])
    return out


def s_lute():
    """a troubadour's arpeggio on a gut-strung lute (D dorian)."""
    sec = 2.4
    notes = [(0.00, 146.8), (0.11, 220.0), (0.22, 293.7), (0.33, 349.2), (0.46, 440.0), (0.62, 392.0), (0.80, 293.7), (1.00, 220.0)]
    parts = []
    for t0, f in notes:
        k = karplus(1.4, f, 0.9965, 0.55) * env_ad(1.4, 0.002, 0.9)
        parts.append((k, 0.8, t0))
    x = mix(sec, *parts)
    body = bandpass(x, 230, 160) * 0.6 + bandpass(x, 1100, 600) * 0.3
    return reverb(x * 0.7 + body, 1.6, 0.35)


def s_horn():
    """a war horn sounding the charge: two rising calls."""
    sec = 2.2
    t = tt(sec)
    f = curve(sec, [(0, 98), (0.08, 110), (0.8, 110), (0.95, 146.8), (sec, 146.8)])
    f = f * (1 + 0.006 * np.sin(2 * np.pi * 5.2 * t) * np.clip((t - 0.25) * 3, 0, 1))
    src = osc(f, "saw") * 0.7 + osc(f * 1.003, "saw") * 0.5 + osc(f * 0.5, "sine") * 0.4
    bright = fn_curve([(0, 400), (0.15, 1800), (0.8, 1500), (0.95, 2400), (sec, 1200)])
    y = lowpass(src, bright, 2)
    y = y * curve(sec, [(0, 0), (0.12, 1), (0.82, 0.85), (0.9, 0.6), (1.0, 1), (sec - 0.4, 0.8), (sec, 0)])
    return reverb(drive(y, 1.4), 2.6, 0.45)


def s_gallop():
    """a host of horses at full gallop."""
    sec = 1.8
    parts = []
    for horse, off in enumerate((0.0, 0.13, 0.27)):
        for stride in range(5):
            for k, dt in enumerate((0.0, 0.07, 0.17, 0.24)):
                t0 = max(0.0, off + stride * 0.36 + dt + rng.uniform(-0.01, 0.01))
                if t0 > sec - 0.15:
                    continue
                hit = thump(0.14, 150 - horse * 15, 60, 0.035, click=0.6) + lowpass(white(0.14), 900) * env_exp(0.14, 0.03) * 0.5
                parts.append((hit, 0.55 + 0.15 * (k % 2), t0))
    x = mix(sec, *parts)
    rumble = lowpass(colored(sec, 2.0), 180) * env_ad(sec, 0.1, 0.5) * 0.6
    return reverb(x + rumble, 1.2, 0.2)


def s_snowfield_echo():
    sec = 1.45
    glass = partials(sec, [523.25, 784, 1110, 1715], [0.62, 0.24, 0.12, 0.06], [0.62, 0.5, 0.4, 0.3])
    return reverb(glass * fade(np.ones(N(sec)), 0.015, 0.28), 1.15, 0.34)


def s_enuma_pressure():
    sec = 1.90
    rise = curve(sec, [(0, 38), (0.8, 87), (1.65, 248), (sec, 295)])
    tone = osc(rise) * 0.58 + osc(rise * 1.019) * 0.24
    wind = swoosh(sec, 280, 1300, 2200, bw=950, peak=0.32)
    return (tone + wind) * env_ad(sec, 1.6, 0.18)


# ============================================================================ v2: weight you can hear
# The first heavy hitters put almost all their energy below 40 Hz, which most speakers and headphones cannot play,
# so impacts and thunder came out as a dull puff. These keep a sub, but drive it so its harmonics land at 100-400 Hz,
# and lead with a bright crack and a crunchy middle, the parts the ear actually hears as "huge".
def hp(x, fc=32):
    return highpass(x, fc, 2)


def crack(sec=0.03, hp_f=1500, bright=9000):
    """the leading edge: a very short, very bright burst."""
    return lowpass(highpass(white(sec), hp_f), bright) * env_exp(sec, sec / 4, 0.0003)


def body(sec, f0, f1, decay, drv=2.4):
    """a pitched-down thump, saturated so its weight survives small speakers."""
    f = curve(sec, [(0, f0), (min(0.06, sec), f1 * 1.3), (min(0.25, sec), f1), (sec, f1 * 0.9)])
    return drive(osc(f) * env_exp(sec, decay, 0.0015), drv)


def crunch(sec, fc, bw, decay):
    return drive(bandpass(colored(sec, 0.6), fc, bw) * env_exp(sec, decay, 0.001) * 2.0, 1.5)


def debris(sec, rate, decay):
    return lowpass(crackle(sec, rate, 0.004, 700), 6000) * env_exp(sec, decay)


def rumble(sec, fc, decay):
    r = lowpass(colored(sec, 2.0), fc, 3)
    r /= np.abs(r).max() + 1e-9
    return r * env_exp(sec, decay, 0.02)


def tilt(x, fc=110, floor=0.3):
    """low-shelf cut: takes the sub down to `floor` so the audible band carries the sound."""
    return stft_filter(x, lambda f, t: floor + (1 - floor) * f * f / (f * f + fc * fc), 2048)


def loud(x, k=1.6):
    """gentle limiter: lifts the body and tail under the transient."""
    m = np.abs(x).max() + 1e-9
    return np.tanh(k * x / m) / np.tanh(k)


def s_hit(v):
    sec = 0.42
    x = mix(sec, (crack(0.012, 2000), 0.9), (body(sec, [190, 160, 220][v], [85, 75, 95][v], 0.07, 2.5), 0.9),
            (crunch(sec, [900, 700, 1100][v], 700, 0.05), 0.7))
    return hp(loud(tilt(reverb(x, 0.5, 0.12), 140, 0.35), 1.8))


def s_impact(v):
    sec = 1.7
    x = mix(sec, (crack(0.03), 0.8), (body(sec, 140, [58, 52][v], 0.3, 2.4), 1.0),
            (crunch(sec, 500, 500, 0.18), 1.5), (debris(sec, 120, 0.4), 0.7), (rumble(sec, 180, 0.6), 0.5))
    return hp(loud(tilt(reverb(x, 1.4, 0.28))), 40)


def s_impact_big():
    sec = 4.6
    roar = drive(lowpass(colored(sec, 1.2), fn_curve([(0, 5000), (0.15, 2000), (1.2, 500), (sec, 200)]), 3)
                 * env_exp(sec, 0.8, 0.004) * 2.2, 1.6)
    x = mix(sec, (crack(0.06, 1200), 1.0), (body(sec, 120, 48, 0.9, 2.8), 1.1), (roar, 0.9),
            (debris(sec, 160, 1.0), 0.8), (rumble(sec, 160, 1.8), 0.8))
    return hp(loud(tilt(reverb(x, 2.8, 0.35))), 40)


def s_np_release():
    """the moment a Noble Phantasm is let go: a swell that sucks the air in, then the blast and a ringing chord."""
    sec = 4.8
    pre = 0.45
    swell = highpass(colored(pre, 0.7), 300) * curve(pre, [(0, 0), (pre, 1)]) ** 2.2
    riser = lowpass(osc(curve(pre, [(0, 220), (pre, 880)]), "saw"), 3000) * curve(pre, [(0, 0), (pre, 0.5)]) ** 2
    roar = drive(lowpass(colored(sec, 1.1), fn_curve([(0, 6000), (0.2, 2500), (1.5, 600), (sec, 220)]), 3)
                 * env_exp(sec, 0.9, 0.003) * 2.0, 1.5)
    tone = sum(osc(np.full(N(sec), f), "saw") * a for f, a in [(55, 1.0), (82.5, 0.7), (110, 0.5), (165, 0.35)])
    tone = lowpass(tone, fn_curve([(0, 2400), (sec, 500)]), 2) * env_ad(sec, 0.05, 3.6) * 0.35
    shimmer = sparkle(2.5, 30, 2400, 6000, rise=0.2, decay=0.25) * 0.25
    x = mix(sec, (swell, 0.7), (riser, 0.5), (crack(0.05, 1000), 1.0, pre), (body(sec - pre, 110, 46, 1.0, 2.8), 1.1, pre),
            (roar, 0.9, pre), (tone, 1.0, pre), (shimmer, 1.0, pre + 0.1))
    return hp(loud(reverb(x, 3.0, 0.38)))


def s_slam():
    sec = 2.0
    rock = bandpass(crackle(sec, 700, 0.003, 300), 900, 700) * env_exp(sec, 0.25)
    x = mix(sec, (crack(0.025, 1500), 0.8), (body(sec, 130, 50, 0.35, 2.5), 1.0), (rock, 0.9),
            (debris(sec, 140, 0.5), 0.7), (rumble(sec, 150, 0.7), 0.6))
    return hp(loud(tilt(reverb(x, 1.4, 0.3))), 40)


def s_heartbeat():
    """lub-dub: a low thud with a little knock in it, so it can be heard and not just felt."""
    sec = 1.0
    knock = bandpass(colored(0.08, 1.0), 170, 110) * env_exp(0.08, 0.025)
    lub = body(0.35, 95, 52, 0.085, 2.0) + fit(knock, 0.35) * 0.9
    dub = body(0.3, 108, 58, 0.065, 2.0) * 0.8 + fit(knock, 0.3) * 0.6
    return hp(tilt(lowpass(mix(sec, (lub, 1.0), (dub, 1.0, 0.21)), 900), 90, 0.5), 30)


def s_thunder():
    """a close strike: a ripping crack, then the roll of thunder rumbling away in uneven waves."""
    sec = 6.0
    crk = lowpass(highpass(white(0.18), 900), 9000) * env_exp(0.18, 0.035) + lowpass(crackle(0.5, 900, 0.002, 1500), 7000)[:N(0.18)] * 0.6
    rip = bandpass(colored(0.9, 0.6), fn_curve([(0, 2500), (0.9, 700)]), 1200) * env_exp(0.9, 0.22) * (0.5 + 0.5 * np.abs(crackle(0.9, 300, 0.01, 50)) * 3)
    r = bandpass(colored(sec, 1.8), fn_curve([(0, 400), (1.0, 220), (sec, 90)]), 220)
    r /= np.abs(r).max() + 1e-9
    waves = np.interp(tt(sec), np.linspace(0, sec, 14), np.concatenate([[1.0], rng.uniform(0.25, 1.0, 13)]))
    roll = r * env_ad(sec, 0.06, 5.0) * waves
    x = mix(sec, (crk, 1.0), (rip, 0.9, 0.02), (roll, 1.2, 0.05), (body(sec, 90, 52, 1.1, 2.2), 0.4, 0.03))
    return hp(loud(tilt(reverb(x, 3.4, 0.4), 120, 0.35)), 40)


def s_earth():
    """stone tearing up out of the ground: a grinding crunch over a deep heave."""
    sec = 1.6
    crunch_ = bandpass(crackle(sec, 900, 0.003, 300), fn_curve([(0, 600), (0.3, 1400), (sec, 500)]), 900)
    grind = bandpass(colored(sec, 1.2), 380, 260) * (0.6 + 0.4 * np.abs(np.sin(2 * np.pi * 9 * tt(sec))))
    x = crunch_ * env_exp(sec, 0.4, 0.01) * 1.6 + grind * env_ad(sec, 0.04, 1.1) * 1.0 + body(sec, 85, 55, 0.45, 2.4) * 0.8
    return hp(loud(tilt(reverb(x, 1.4, 0.25))), 40)


def s_enuma_collision():
    sec = 3.0
    ring = partials(sec, [244, 405, 732, 1190], [0.35, 0.25, 0.1, 0.05], [0.7, 0.46, 0.35, 0.26])
    sand = lowpass(colored(sec, 0.8), 540) * env_ad(sec, 0.55, 1.8) * 0.3
    x = mix(sec, (crack(0.05, 1200), 1.0), (body(sec, 130, 57, 0.66, 2.6), 1.0), (crunch(sec, 700, 600, 0.3), 0.6),
            (ring, 1.0), (sand, 1.0), (debris(sec, 120, 0.8), 0.6))
    return hp(loud(tilt(reverb(x, 1.8, 0.26))), 40)


# --- the sounds that used to be hand-placed files, now made here like the rest
def s_critical():
    sec = 0.7
    x = mix(sec, (metal(sec, 1800, decay=0.25, bright=1.2), 0.5), (body(0.3, 200, 90, 0.06, 2.2), 0.8), (crack(0.01, 3000), 0.6))
    return reverb(x, 0.6, 0.18)


def s_explosion():
    sec = 2.4
    fire = drive(lowpass(colored(sec, 1.0), fn_curve([(0, 7000), (0.1, 3500), (0.8, 900), (sec, 300)]), 3)
                 * env_exp(sec, 0.55, 0.002) * 2.2, 1.7)
    x = mix(sec, (crack(0.04, 1200), 1.0), (body(sec, 125, 50, 0.5, 2.6), 1.0), (fire, 0.9),
            (debris(sec, 200, 0.7), 0.8), (rumble(sec, 170, 1.0), 0.5))
    return hp(loud(tilt(reverb(x, 1.8, 0.3))), 40)


def s_shield():
    sec = 1.0
    shimmer = sparkle(0.8, 10, 2500, 5000, decay=0.12) * 0.25
    x = mix(sec, (metal(sec, 420, decay=0.5), 0.6), (body(0.3, 150, 90, 0.07, 2.0), 0.7), (shimmer, 1.0, 0.03), (crack(0.008, 2500), 0.4))
    return reverb(x, 0.8, 0.22)


def s_command_seal():
    """a Command Seal burning: a deep pulse, a struck bell and a rising shimmer of light."""
    sec = 2.3
    bell = partials(sec, [440, 440 * 2.32, 440 * 4.25, 440 * 6.63], [0.6, 0.3, 0.16, 0.08], [1.2, 0.8, 0.5, 0.3], 0.002)
    voice = sum(formant_voice(1.6, f, "a", breath=0.04) for f in (220, 277.2, 329.6)) * env_ad(1.6, 0.25, 1.0) * 0.18
    shimmer = sparkle(1.6, 40, 1500, 4500, rise=0.8, decay=0.2) * 0.3
    x = mix(sec, (body(0.6, 90, 48, 0.2, 2.0), 0.8), (bell, 1.0), (voice, 1.0, 0.05), (shimmer, 1.0, 0.1))
    return reverb(x, 2.0, 0.35)


def bell_note(sec, f, decay=0.6):
    return partials(sec, [f, f * 2.0, f * 3.01, f * 4.2], [1.0, 0.4, 0.2, 0.08], [decay, decay * 0.6, decay * 0.4, decay * 0.25], 0.001)


def s_buff():
    sec = 1.3
    notes = [523.25, 659.25, 783.99, 1046.5]
    x = mix(sec, *[(bell_note(0.9, f), 0.5, i * 0.07) for i, f in enumerate(notes)], (sparkle(1.0, 24, 2000, 5000, rise=0.6), 0.25, 0.1))
    return reverb(x, 1.2, 0.3)


def s_heal():
    sec = 1.8
    chord_ = sum(bell_note(sec, f, 1.0) for f in (392.0, 493.9, 587.3, 740.0)) * env_ad(sec, 0.12, 1.2)
    return reverb(chord_ * 0.4 + sparkle(sec, 20, 1800, 4200, decay=0.3) * 0.2, 1.6, 0.35)


def s_stealth():
    sec = 1.3
    air = swoosh(sec, 3000, 1600, 500, bw=1400, peak=0.2, power=0.4)
    return reverb(highpass(air, 200) * env_ad(sec, 0.05, 1.0), 1.0, 0.3)


def s_summon():
    sec = 1.6
    swell = chord(sec, [261.6, 329.6, 392.0, 523.25], "saw", 0.006, 3000) * env_ad(sec, 0.04, 1.3) * 0.5
    x = mix(sec, (crack(0.03, 1500), 0.6), (swell, 1.0), (sparkle(1.3, 30, 2000, 6000, decay=0.2), 0.3, 0.05),
            (body(0.5, 140, 70, 0.12, 2.0), 0.6))
    return reverb(x, 1.6, 0.32)


def s_deny():
    """refused: a muted knock and a short falling hum (not a gated buzz, which reads as a busy tone)."""
    sec = 0.4
    knock = bandpass(colored(0.12, 0.8), 260, 160) * env_exp(0.12, 0.03)
    hum = lowpass(osc(curve(sec, [(0, 180), (sec, 110)]), "tri"), 600) * env_ad(sec, 0.01, 0.3) * 0.5
    return mix(sec, (knock, 1.0), (hum, 0.8, 0.02))


def s_throw():
    return swoosh(0.42, 500, 2500, 800, bw=1500, peak=0.35)


def s_shoot():
    """something launched: a snap, a rush of air and a small push."""
    sec = 0.55
    return mix(sec, (crack(0.008, 2500), 0.6), (swoosh(sec, 1200, 3000, 900, bw=1800, peak=0.12), 0.8),
               (body(0.2, 220, 120, 0.04, 2.0), 0.5))


def s_magic():
    sec = 1.1
    shimmer = fm(np.full(N(sec), 880), 1.41, curve(sec, [(0, 4), (sec, 0.5)]), sec) * env_exp(sec, 0.35, 0.005)
    return reverb(shimmer * 0.5 + sparkle(sec, 20, 1800, 5000, decay=0.18) * 0.3, 1.2, 0.3)


def s_gunshot(v):
    """a firearm: the supersonic crack, the muzzle blast, and the report coming back off the surroundings."""
    sec = 1.3
    n = N(0.0024)
    nwave = np.concatenate([np.linspace(1, -1, n), np.zeros(N(sec) - n)])
    blast = lowpass(white(0.08), [4000, 3200, 4800][v]) * env_exp(0.08, 0.018, 0.0003)
    x = mix(sec, (nwave, 0.5), (blast, 1.0), (body(0.25, 170, [75, 68, 82][v], 0.045, 2.6), 0.9), (crack(0.006, 4000), 0.5))
    out = x + np.concatenate([np.zeros(N(0.12)), lowpass(x, 2200)[:-N(0.12)]]) * 0.28 \
            + np.concatenate([np.zeros(N(0.31)), lowpass(x, 1500)[:-N(0.31)]]) * 0.14
    return hp(loud(tilt(reverb(out, 1.2, 0.22), 160, 0.3), 1.8), 50)


def s_clock():
    """Time Alter: a clockwork ticking that races faster and faster, then rings."""
    sec = 1.8
    out = np.zeros(N(sec))
    t, gap = 0.0, 0.2
    while t < 1.45:
        tick = fit(highpass(white(0.01), 2500) * env_exp(0.01, 0.0015) * 0.6, 0.06) + partials(0.06, [3150, 4720], [0.4, 0.2], [0.02, 0.012])
        o = N(t)
        out[o:o + len(tick)] += tick[:len(out) - o]
        t += gap
        gap = max(0.028, gap * 0.82)
    rise = osc(curve(sec, [(0, 300), (1.45, 1200), (sec, 1200)])) * curve(sec, [(0, 0), (1.45, 0.15), (sec, 0)])
    ding = fit(np.concatenate([np.zeros(N(1.45)), bell_note(sec - 1.45, 1568, 0.3)]), sec)
    return reverb(out + rise + ding * 0.5, 0.9, 0.25)


def s_glass_bell():
    """a bell of glass: one clear strike whose inharmonic partials die away at their own rates.
    (No detuned pairs: their beating made it trill like a telephone.)"""
    sec = 2.6
    f = 1100
    ratios = [1, 2.32, 4.25, 6.63, 9.38]
    a = partials(sec, [f * r for r in ratios], [1, 0.45, 0.25, 0.12, 0.06], [1.4, 0.9, 0.55, 0.3, 0.18], 0.0)
    tap = highpass(white(0.006), 3000) * env_exp(0.006, 0.001)
    return reverb(a * 0.5 + fit(tap, sec) * 0.3, 2.0, 0.35)


def s_flood():
    """a flood coming: a wall of rushing water swelling up, a deep surge under it, spray thrown off its crest"""
    sec = 3.2
    n = len(white(sec))
    t = np.arange(n) / SR
    swell = np.clip(t / 1.1, 0, 1) ** 1.6 * np.exp(-np.clip(t - 1.6, 0, None) * 1.3)
    rush = bandpass(white(sec), 900, 1400) * 0.55 + bandpass(white(sec), 2600, 2200) * 0.25
    surge = lowpass(white(sec), 160) * 3.0
    spray = np.zeros(n)
    rng = np.random.default_rng(11)
    for _ in range(26):
        at = int(rng.uniform(0.5, 2.6) * SR)
        burst = highpass(white(0.12), 3000) * env_exp(0.12, 0.03)
        end = min(n, at + len(burst))
        spray[at:end] += burst[:end - at] * rng.uniform(0.15, 0.4)
    x = (rush + surge) * swell + spray * swell
    return reverb(tilt(x, 120, 0.5), 1.8, 0.3)


def s_bell_toll():
    """one toll of a great bell: struck once, its hum and nominal ringing on long after the clang
    (inharmonic partials, no detuned pairs, so it does not trill)"""
    sec = 4.6
    f = 174.0
    ratios = [0.5, 1.0, 1.19, 1.5, 2.0, 2.52, 2.67, 3.01, 4.0]
    amps = [0.55, 0.7, 0.45, 0.25, 0.6, 0.18, 0.22, 0.12, 0.08]
    decays = [3.6, 2.8, 2.0, 1.5, 1.8, 0.9, 0.8, 0.5, 0.35]
    ring = partials(sec, [f * r for r in ratios], amps, decays, 0.0)
    strike = fit(highpass(white(0.02), 1800) * env_exp(0.02, 0.004) * 0.6, 0.12) + body(0.12, 520, 300, 0.04) * 0.25
    return reverb(ring * 0.55 + fit(strike, sec), 2.6, 0.4)


def s_shears():
    """great shears: steel sliding on steel as they open, then the snap of the blades meeting"""
    sec = 0.9
    n = len(white(sec))
    t = np.arange(n) / SR
    slide_env = np.clip(t / 0.05, 0, 1) * np.clip((0.42 - t) / 0.12, 0, 1)
    scrape = np.zeros(n)
    for fc in (2400, 3600, 5200):
        scrape += bandpass(white(sec), fc, 500)
    scrape *= slide_env * 0.35
    snap = np.zeros(n)
    at = int(0.46 * SR)
    hit = crack(0.03, 2000, 9000) * 0.9
    tone = partials(0.4, [3150, 4870, 6620], [1, 0.6, 0.35], [0.16, 0.1, 0.07], 0.0) * 0.45
    snap[at:at + len(hit)] += hit
    snap[at:at + len(tone)] += tone[:n - at]
    return reverb(scrape + snap, 0.8, 0.2)


# name -> (subtitle id, [generators])
SOUNDS = {
    "summon.chant": ("summon_chant", [s_chant]),
    "summon.burst": ("summon_burst", [s_summon_burst]),
    "summon.draw": ("summon_draw", [s_chalk]),
    "seal.use": ("seal_use", [s_seal]),
    "servant.materialize": ("materialize", [s_materialize]),
    "servant.dematerialize": ("dematerialize", [s_dematerialize]),
    "np.charge": ("np_charge", [s_np_charge]),
    "np.release": ("np_release", [s_np_release]),
    "np.beam": ("np_beam", [s_beam]),
    "np.holy": ("np_holy", [s_holy]),
    "blade.swing": ("swing", [lambda: s_swing(0), lambda: s_swing(1), lambda: s_swing(2)]),
    "blade.heavy": ("swing_heavy", [lambda: s_heavy(0), lambda: s_heavy(1)]),
    "combat.hit": ("hit", [lambda: s_hit(0), lambda: s_hit(1), lambda: s_hit(2)]),
    "blade.hit": ("clang", [lambda: s_clang(0), lambda: s_clang(1), lambda: s_clang(2)]),
    "blade.sheath": ("sheath", [s_sheath]),
    "blade.shing": ("shing", [s_shing]),
    "wind.burst": ("wind", [s_wind]),
    "spear.thrust": ("thrust", [lambda: s_thrust(0), lambda: s_thrust(1)]),
    "spear.curse": ("curse", [s_curse]),
    "gate.open": ("gate_open", [s_gate_open]),
    "gate.fire": ("gate_fire", [lambda: s_gate_fire(0), lambda: s_gate_fire(1)]),
    "impact": ("impact", [lambda: s_impact(0), lambda: s_impact(1)]),
    "impact.big": ("impact_big", [s_impact_big]),
    "chain": ("chain", [s_chain, s_chain]),
    "np.rupture": ("rupture", [s_rupture]),
    "petrify": ("petrify", [s_petrify]),
    "wings": ("wings", [s_wings]),
    "dive": ("dive", [s_dive]),
    "magic.cast": ("magic_cast", [s_cast]),
    "magic.bolt": ("magic_bolt", [lambda: s_bolt(0), lambda: s_bolt(1)]),
    "magic.laser": ("magic_laser", [s_laser]),
    "magic.teleport": ("teleport", [s_teleport]),
    "magic.shatter": ("shatter", [s_shatter]),
    "rune": ("rune", [s_rune]),
    "roar": ("roar", [s_roar]),
    "slam": ("slam", [s_slam]),
    "heartbeat": ("heartbeat", [s_heartbeat]),
    "barrier": ("barrier", [s_barrier]),
    "whoosh": ("whoosh", [lambda: s_whoosh(0), lambda: s_whoosh(1)]),
    "thunder": ("thunder", [s_thunder]),
    "music.lute": ("lute", [s_lute]),
    "war.horn": ("war_horn", [s_horn]),
    "gallop": ("gallop", [s_gallop]),
    "earth.rise": ("earth_rise", [s_earth, s_earth]),
    "snowfield.echo": ("snowfield_echo", [s_snowfield_echo]),
    "snowfield.pressure": ("snowfield_pressure", [s_enuma_pressure]),
    "snowfield.collision": ("snowfield_collision", [s_enuma_collision]),
    "critical.hit": ("critical_hit", [s_critical]),
    "explosion": ("explosion", [s_explosion]),
    "shield": ("shield", [s_shield]),
    "command_seal": ("command_seal", [s_command_seal]),
    "buff": ("buff", [s_buff]),
    "shoot": ("shoot", [s_shoot]),
    "heal": ("heal", [s_heal]),
    "stealth": ("stealth", [s_stealth]),
    "summon": ("summon", [s_summon]),
    "deny": ("deny", [s_deny]),
    "throw": ("throw", [s_throw]),
    "magic": ("magic", [s_magic]),
    "gunshot": ("gunshot", [lambda: s_gunshot(0), lambda: s_gunshot(1), lambda: s_gunshot(2)]),
    "clock.accel": ("clock_accel", [s_clock]),
    "glass_bell": ("glass_bell", [s_glass_bell]),
    "flood": ("flood", [s_flood]),
    "bell_toll": ("bell_toll", [s_bell_toll]),
    "shears": ("shears", [s_shears]),
}

# where each sound's files live, for the ones whose folder is not simply their dotted name
PATHS = {
    "critical.hit": ["combat/critical_hit"], "explosion": ["impact/explosion"], "shield": ["combat/shield"],
    "command_seal": ["seal/command_seal"], "buff": ["magic/buff"], "shoot": ["combat/shoot"], "heal": ["magic/heal"],
    "stealth": ["magic/stealth"], "summon": ["summon/summon"], "deny": ["combat/deny"], "throw": ["combat/throw"],
    "magic": ["magic/magic"], "impact.big": ["impact/big"], "np.release": ["np/release"],
    "gunshot": ["combat/gunshot_1", "combat/gunshot_2", "combat/gunshot_3"], "clock.accel": ["magic/clock_accel"],
    "glass_bell": ["magic/glass_bell"],
    "flood": ["np/flood"], "bell_toll": ["magic/bell_toll"], "shears": ["combat/shears"],
}


def write_wav(path, x):
    pcm = (np.clip(x, -1, 1) * 32767).astype(np.int16)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())


def main(only=None):
    tmp = tempfile.mkdtemp()
    # keep entries this script does not make (the music tracks from gen_music.py)
    path = os.path.join(ROOT, "sounds.json")
    manifest = json.load(open(path, encoding="utf-8")) if os.path.exists(path) else {}
    for name, (sub, gens) in SOUNDS.items():
        if only and name not in only:
            continue
        files = []
        for i, g in enumerate(gens):
            x = master(g())
            rel = PATHS[name][i] if name in PATHS else name.replace(".", "/") + (f"_{i + 1}" if len(gens) > 1 else "")
            wav = os.path.join(tmp, rel.replace("/", "_") + ".wav")
            write_wav(wav, x)
            out = os.path.join(SND, rel + ".ogg")
            os.makedirs(os.path.dirname(out), exist_ok=True)
            subprocess.run([FFMPEG, "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "6", out], check=True)
            files.append("grailwar:" + rel)
        manifest[name] = {"subtitle": "subtitles.grailwar." + sub, "sounds": files}
        print(f"{name}: {len(files)} file(s)")
    with open(path, "w", encoding="utf-8") as f:
        json.dump(manifest, f, indent=1)
    shutil.rmtree(tmp, ignore_errors=True)


if __name__ == "__main__":
    import sys
    main(sys.argv[1:] or None)
