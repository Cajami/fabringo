"""Generate only B5 auditions in work/ with edge-tts, NumPy and FFmpeg."""

import asyncio
import subprocess
import wave
from pathlib import Path

import edge_tts
import numpy as np


ORIGINAL = Path(__file__).resolve().parents[4] / "work" / "voz-b5-edge"
ROOT = ORIGINAL.with_name("voz-b5-edge-v2")
RATE = 24000
VOICES = ("es-PE-AlexNeural", "es-PE-CamilaNeural", "es-MX-DaliaNeural", "es-MX-JorgeNeural")


def silence(seconds):
    return np.zeros(round(seconds * RATE), dtype="<i2")


def save(path, samples):
    with wave.open(str(path), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", ""))
        out.writeframes(samples.tobytes())


async def word(voice, text, speed, folder):
    source = folder / f"{text}-{speed}.mp3"
    previous = ORIGINAL / folder.name / source.name
    if previous.is_file() and previous.stat().st_size:
        source = previous
    if not source.exists() or not source.stat().st_size:
        speech = edge_tts.Communicate(text + ".", voice, rate=speed)
        data = b"".join([part["data"] async for part in speech.stream() if part["type"] == "audio"])
        source.write_bytes(data)
    raw = subprocess.check_output([
        "ffmpeg", "-v", "error", "-i", str(source), "-ar", str(RATE),
        "-ac", "1", "-f", "f32le", "pipe:1",
    ])
    samples = np.frombuffer(raw, dtype="<f4")
    # Trim padding without cutting the onset of the consonant.
    frame = RATE // 100
    rms = np.sqrt(np.mean(samples[:len(samples) // frame * frame].reshape(-1, frame) ** 2, axis=1))
    active = np.flatnonzero(rms > rms.max() * .023)
    if not active.size:
        raise ValueError(f"Sin voz en {source}")
    samples = samples[max(0, active[0] - 3) * frame:(active[-1] + 4) * frame]
    gain = .22 / np.sqrt(np.mean(samples ** 2))
    audio = np.rint(.91 * np.tanh(samples * gain / .91) * 32767).astype("<i2")
    save(folder / f"{text}.wav", audio)
    return audio


async def preview(voice):
    name = voice.split("-")[-1].removesuffix("Neural")
    folder = ROOT / name
    folder.mkdir(parents=True, exist_ok=True)
    letter = await word(voice, "B", "-48%", folder)
    five = await word(voice, "Cinco", "-12%", folder)
    call = np.concatenate((letter, silence(.75), five))
    result = np.concatenate((silence(.15), call, silence(1.4), call, silence(.25)))
    save(ROOT / f"{name}-B5.wav", result)
    print(name, len(letter) / RATE, len(five) / RATE, flush=True)
    return result


async def main():
    calls = await asyncio.gather(*(preview(voice) for voice in VOICES))
    save(ROOT / "Comparacion.wav", np.concatenate([
        np.concatenate((call, silence(1.6))) for call in calls
    ]))


if __name__ == "__main__":
    asyncio.run(main())
