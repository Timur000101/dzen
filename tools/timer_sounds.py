#!/usr/bin/env python3
"""Звуки окончания сессии: синтезирует app/src/main/res/raw/timer_*.ogg.

Запуск из корня репозитория: python3 tools/timer_sounds.py
Нужен ffmpeg с libvorbis. Основные тоны — от 520 Гц: ниже динамик телефона почти не звучит.
"""

import math
import struct
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

RATE = 48_000
OUT = Path("app/src/main/res/raw")

# Обертоны: (отношение к основному тону, громкость, во сколько раз быстрее затухает).
BOWL = [(1.0, 1.0, 1.0), (1.003, 0.6, 1.0), (2.71, 0.55, 1.7), (2.718, 0.3, 1.7), (5.15, 0.22, 3.2), (8.1, 0.07, 6.0)]
BELL = [(1.0, 1.0, 1.0), (1.002, 0.15, 1.0), (2.0, 0.45, 1.5), (3.01, 0.28, 2.2), (4.17, 0.16, 3.5), (5.43, 0.08, 5.0)]
WOOD = [(1.0, 1.0, 1.0), (2.0, 0.18, 1.6), (3.93, 0.42, 3.5), (9.2, 0.12, 9.0)]


def strike(track, at, freq, partials, decay, gain, attack=0.004):
    """Один удар: сумма обертонов, каждый затухает по-своему. decay — за сколько секунд тон стихает на 60 дБ."""
    start = int(at * RATE)
    for ratio, amp, faster in partials:
        k = math.log(1000) * faster / decay
        w = 2 * math.pi * freq * ratio
        for i in range(start, len(track)):
            t = (i - start) / RATE
            env = math.exp(-k * t)
            if env < 1e-4:
                break
            track[i] += gain * amp * env * min(1.0, t / attack) * math.sin(w * t)


def work_end():
    """Конец фокуса: три удара колокольчика вниз — можно отпустить."""
    track = [0.0] * int(5.0 * RATE)
    for at, freq, gain in [(0.0, 1174.66, 0.9), (0.75, 880.0, 0.95), (1.5, 587.33, 1.0)]:
        strike(track, at, freq, BELL, 3.4, gain)
    return track


def rest_end():
    """Конец отдыха: деревянные пластинки вверх, дважды — пора возвращаться."""
    track = [0.0] * int(3.2 * RATE)
    for start in (0.0, 1.1):
        for i, freq in enumerate((587.33, 880.0, 1174.66)):
            strike(track, start + i * 0.17, freq, WOOD, 1.3, 0.85 + 0.075 * i, attack=0.002)
    return track


def silence_end():
    """Конец тишины: два удара поющей чаши с мягким началом, чтобы не вздрогнуть."""
    track = [0.0] * int(7.0 * RATE)
    for at, gain in [(0.0, 0.8), (2.4, 1.0)]:
        strike(track, at, 523.25, BOWL, 6.0, gain, attack=0.03)
    return track


def save(name, track):
    # Конец плавно сводится к нулю, иначе обрыв слышен как щелчок.
    fade = int(0.4 * RATE)
    for i in range(fade):
        track[-1 - i] *= i / fade
    peak = max(map(abs, track))
    # −1,5 дБ от максимума: телефон часто лежит в другой комнате, а звук короткий.
    pcm = struct.pack(f"<{len(track)}h", *(int(x / peak * 0.84 * 32767) for x in track))
    with tempfile.TemporaryDirectory() as tmp:
        wav = Path(tmp) / "sound.wav"
        with wave.open(str(wav), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes(pcm)
        subprocess.run(
            ["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", str(wav), "-map_metadata", "-1",
             "-c:a", "libvorbis", "-q:a", "5", str(OUT / f"{name}.ogg")],
            check=True,
        )


if __name__ == "__main__":
    if not OUT.is_dir():
        sys.exit("Запусти из корня репозитория: python3 tools/timer_sounds.py")
    save("timer_work_end", work_end())
    save("timer_rest_end", rest_end())
    save("timer_silence_end", silence_end())
