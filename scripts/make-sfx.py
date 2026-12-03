#!/usr/bin/env python3
"""Synthesizes the game's sound effects (original, no third-party audio)."""
import math, struct, wave
from pathlib import Path

RATE = 44100
OUT = Path(__file__).resolve().parent.parent / "app/src/main/assets/sfx"


def tone(freq_from, freq_to, seconds, volume=0.5, decay=5.0, wobble=0.0):
    n = int(RATE * seconds)
    phase, samples = 0.0, []
    for i in range(n):
        t = i / n
        freq = freq_from + (freq_to - freq_from) * t
        freq *= 1.0 + wobble * math.sin(2 * math.pi * 14 * i / RATE)
        phase += 2 * math.pi * freq / RATE
        envelope = min(1.0, i / (RATE * 0.005)) * math.exp(-decay * t) * min(1.0, (n - i) / (RATE * 0.01))
        samples.append(volume * envelope * (math.sin(phase) + 0.25 * math.sin(2 * phase)) / 1.25)
    return samples


def notes(freqs, each, last):
    out = []
    for i, f in enumerate(freqs):
        out += tone(f, f, last if i == len(freqs) - 1 else each, decay=3.0)
    return out


SOUNDS = {
    "pop": tone(420, 980, 0.12, volume=0.7, decay=3.0),
    "boing": tone(260, 150, 0.30, volume=0.5, decay=2.5, wobble=0.12),
    "word": notes([659, 784, 1047], 0.10, 0.35),
    "level": notes([523, 659, 784, 659, 784, 1047], 0.12, 0.60),
    "click": tone(700, 700, 0.05, volume=0.4),
}

OUT.mkdir(parents=True, exist_ok=True)
for name, samples in SOUNDS.items():
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(32767 * s)) for s in samples))
