"""Audition isolated letters and B5 without writing to the app's assets."""

import argparse
import subprocess
import wave
from pathlib import Path

import numpy as np
from piper import PiperVoice

from generate_calls import LETTERS, synthesize


def process(samples, rate, filters):
    result = subprocess.run([
        "ffmpeg", "-v", "error", "-f", "s16le", "-ar", str(rate), "-ac", "1",
        "-i", "pipe:0", "-af", filters, "-f", "s16le", "pipe:1",
    ], input=samples.tobytes(), stdout=subprocess.PIPE, check=True)
    return np.frombuffer(result.stdout, dtype="<i2")


def level(samples, rate):
    # Bring up quieter syllables while leaving headroom for playback.
    rms = np.sqrt(np.mean((samples.astype(float) / 32768) ** 2))
    gain = min(5, max(1.5, 0.215 / rms))
    return process(samples, rate, f"volume={gain},alimiter=limit=0.87:level=false:latency=true")


def save(path, samples, rate):
    with wave.open(str(path), "wb") as file:
        file.setparams((1, 2, rate, 0, "NONE", ""))
        file.writeframes(samples.tobytes())


def trim(samples, rate):
    # Measure speech instead of stretching Piper's trailing silence.
    size = rate // 100
    frames = samples[:len(samples) // size * size].reshape(-1, size).astype(float)
    active = np.flatnonzero(np.mean(frames ** 2, axis=1) > 300 ** 2)
    if not active.size:
        raise ValueError("No se detectó voz")
    audio = samples[max(0, active[0] - 2) * size:(active[-1] + 3) * size].copy()
    ramp = np.linspace(0, 1, rate // 200)
    audio[:len(ramp)] = audio[:len(ramp)] * ramp
    audio[-len(ramp):] = audio[-len(ramp):] * ramp[::-1]
    return audio


def preview(model, destination, scales):
    voice = PiperVoice.load(model)
    rate = voice.config.sample_rate
    destination.mkdir(parents=True, exist_ok=True)

    def silence(seconds):
        return np.zeros(round(rate * seconds), dtype="<i2")

    letters = []
    for letter, name, scale in zip("BINGO", LETTERS, scales):
        audio = trim(synthesize(voice, name + ".", scale), rate)
        target = .72 if letter == "N" else .60
        tempo = max(.60, len(audio) / (rate * target))
        if tempo < .95:
            audio = process(audio, rate, f"rubberband=tempo={tempo}:pitch=1")
        audio = level(trim(audio, rate), rate)
        save(destination / f"{letter}.wav", audio, rate)
        letters.append(audio)
        print(destination.name, letter, round(len(audio) / rate, 3))

    five = level(trim(synthesize(voice, "Cinco.", 1.05), rate), rate)
    save(destination / "cinco.wav", five, rate)
    parts = []
    for gap in (650, 950):
        phrase = np.concatenate((letters[0], silence(gap / 1000), five))
        call = np.concatenate((phrase, silence(1.4), phrase))
        save(destination / f"B5-{gap}.wav", call, rate)
        parts.extend((call, silence(2)))
    for letter in letters:
        parts.extend((letter, silence(.65)))
    save(destination / "comparacion.wav", np.concatenate(parts), rate)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--female", type=Path, required=True)
    parser.add_argument("--male", type=Path, required=True)
    args = parser.parse_args()
    output = Path(__file__).resolve().parents[3] / "work" / "prueba-voz-v2"
    preview(args.female, output / "Daniela", (1.65, 1.8, 1.45, 1.65, 1.8))
    preview(args.male, output / "Ald", (1.75, 3.5, 1.05, 1.55, 3.5))
