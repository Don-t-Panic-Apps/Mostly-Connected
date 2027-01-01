"""Crea i suoni dell'arrivo in un mondo nuovo: python3 strumenti/suoni-arrivo.py. Servono numpy e ffmpeg.

"adventure" accompagna la corsa di Ed per tre secondi e mezzo, "arrived" è l'accordo dell'arrivo.
"""
import subprocess, wave
from pathlib import Path
import numpy as np

RATE = 44100
OUT = Path(__file__).parent.parent / "app/src/main/res/raw"
rng = np.random.default_rng(7)

def hz(midi): return 440 * 2 ** ((midi - 69) / 12)

def pluck(midi, length, decay):
    """Un colpo di marimba: fondamentale, quarta armonica breve, attacco morbido."""
    t = np.arange(int(length * RATE)) / RATE
    f = hz(midi)
    s = np.sin(2 * np.pi * f * t) * np.exp(-t * decay) + 0.28 * np.sin(2 * np.pi * 3.93 * f * t) * np.exp(-t * decay * 4) + 0.12 * np.sin(4 * np.pi * f * t) * np.exp(-t * decay * 1.6)
    return s * np.minimum(1, t / 0.004)

def put(track, at, sound, gain):
    i = int(at * RATE); n = min(len(sound), len(track) - i)
    if n > 0: track[i:i + n] += gain * sound[:n]

def shaker(length):
    t = np.arange(int(length * RATE)) / RATE
    return np.diff(rng.normal(size=len(t)), prepend=0) * np.exp(-t * 60)

def save(name, track, peak):
    track = track / np.abs(track).max() * peak
    wav = OUT / f"{name}.wav"
    with wave.open(str(wav), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes((track * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", OUT / f"{name}.ogg"], check=True)
    wav.unlink()

# La corsa: un arpeggio che sale su quattro accordi, sempre più fitto.
run = np.zeros(int(3.7 * RATE))
beat = 0.1675
chords = [(60, 64, 67, 72), (57, 60, 64, 69), (65, 69, 72, 77), (67, 71, 74, 79)]
for step in range(20):
    chord = chords[step // 5 if step < 20 else 3]
    at = 0.12 + step * beat
    put(run, at, pluck(chord[step % 4] + (12 if step >= 15 else 0), 0.7, 7), 0.42 + 0.02 * step)
    put(run, at, shaker(0.08), 0.05 + 0.004 * step)
    if step % 5 == 0: put(run, at, pluck(chord[0] - 24, 1.1, 3.2), 0.7)
# Il soffio che porta all'arrivo.
t = np.arange(int(0.9 * RATE)) / RATE
put(run, 2.6, np.convolve(rng.normal(size=len(t)), np.ones(24) / 24, "same") * (t / 0.9) ** 2.5, 0.5)
run[-int(0.08 * RATE):] *= np.linspace(1, 0, int(0.08 * RATE))
save("adventure", run, 0.42)

# L'arrivo: l'accordo di do, sgranato, con le note alte che brillano.
end = np.zeros(int(2.4 * RATE))
put(end, 0, pluck(36, 2.2, 2), 0.9)
for i, m in enumerate((60, 64, 67, 72, 76)): put(end, 0.035 * i, pluck(m, 2.2, 2.6), 0.5)
for i, m in enumerate((79, 84, 88, 91)): put(end, 0.26 + 0.09 * i, pluck(m, 1.4, 4), 0.26)
end[-int(0.5 * RATE):] *= np.linspace(1, 0, int(0.5 * RATE))
save("arrived", end, 0.55)
