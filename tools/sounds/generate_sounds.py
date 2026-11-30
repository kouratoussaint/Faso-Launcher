#!/usr/bin/env python3
"""Génère les sons d'interface ORIGINAUX de Faso Launcher (synthèse, aucun échantillon externe).

Usage : python3 tools/sounds/generate_sounds.py
Sortie : app/src/main/res/raw/faso_*.wav (PCM 16 bits mono 22 050 Hz). Déterministe.
Sons courts (≤ 0,55 s), doux (crête ≤ -6 dBFS), avec attaque et extinction progressives pour
éviter tout claquement. Inspirés d'une gamme pentatonique (sonorités de balafon stylisées).
"""
import math, pathlib, struct, wave

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/res/raw"

def tone(freq, dur, amp=0.5, decay=8.0, harmonics=((1, 1.0), (2, 0.25), (3.01, 0.12)), attack=0.004):
    """Note percussive façon lame de bois : partiels inharmoniques légers, extinction exponentielle."""
    n = int(RATE * dur)
    out = []
    for i in range(n):
        t = i / RATE
        env = (min(1.0, t / attack)) * math.exp(-decay * t)
        s = sum(a * math.sin(2 * math.pi * freq * h * t) for h, a in harmonics)
        out.append(amp * env * s)
    return out

def silence(dur):
    return [0.0] * int(RATE * dur)

def mix(*parts, offsets=None):
    offsets = offsets or [0.0] * len(parts)
    length = max(int(o * RATE) + len(p) for p, o in zip(parts, offsets))
    buf = [0.0] * length
    for p, o in zip(parts, offsets):
        start = int(o * RATE)
        for i, v in enumerate(p):
            buf[start + i] += v
    return buf

def write(name, samples, peak_db=-6.0):
    # Normalisation à la crête cible, puis fondu de sortie de 5 ms.
    peak = max(abs(s) for s in samples) or 1.0
    target = 10 ** (peak_db / 20)
    fade = int(0.005 * RATE)
    data = []
    for i, s in enumerate(samples):
        g = target / peak
        if i >= len(samples) - fade:
            g *= (len(samples) - i) / fade
        data.append(int(max(-1.0, min(1.0, s * g)) * 32767))
    OUT.mkdir(parents=True, exist_ok=True)
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", v) for v in data))
    print(f"{name}.wav : {len(data) / RATE * 1000:.0f} ms")

# Gamme pentatonique (Hz)
C5, D5, E5, G5, A5, C6 = 523.25, 587.33, 659.25, 783.99, 880.0, 1046.5

write("faso_tap", tone(C6, 0.07, decay=55, harmonics=((1, 1.0), (2.7, 0.15))), peak_db=-12)
write("faso_open", mix(tone(E5, 0.18, decay=18), tone(A5, 0.22, decay=16), offsets=[0, 0.06]), peak_db=-10)
write("faso_close", mix(tone(A5, 0.16, decay=20), tone(E5, 0.2, decay=18), offsets=[0, 0.06]), peak_db=-11)
write("faso_drop", tone(196.0, 0.14, decay=30, harmonics=((1, 1.0), (2.4, 0.3), (4.1, 0.1))), peak_db=-9)
write("faso_delete", mix(tone(D5, 0.14, decay=22), tone(A5 / 2, 0.22, decay=16), offsets=[0, 0.07]), peak_db=-11)
write("faso_success", mix(tone(C5, 0.3, decay=10), tone(E5, 0.3, decay=10), tone(G5, 0.36, decay=9), offsets=[0, 0.08, 0.16]), peak_db=-8)
