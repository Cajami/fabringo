"""Build offline calls from the same isolated words as the approved B5 preview."""

import asyncio
import subprocess
from pathlib import Path

import numpy as np

from preview_edge_b5 import RATE, ROOT, VOICES, silence, word


ASSETS = Path(__file__).resolve().parents[1] / "src/main/assets/calls"
DIRECTORIES = {"Alex": "male", "Camila": "female", "Dalia": "dalia", "Jorge": "jorge"}
UNITS = "cero uno dos tres cuatro cinco seis siete ocho nueve diez once doce trece catorce quince dieciséis diecisiete dieciocho diecinueve veinte veintiuno veintidós veintitrés veinticuatro veinticinco veintiséis veintisiete veintiocho veintinueve".split()
TENS = {3: "treinta", 4: "cuarenta", 5: "cincuenta", 6: "sesenta", 7: "setenta"}


def spelling(n):
    if n < 30:
        return UNITS[n].capitalize()
    tens, units = divmod(n, 10)
    return TENS[tens].capitalize() + (" y " + UNITS[units] if units else "")


async def generate(voice):
    name = voice.split("-")[-1].removesuffix("Neural")
    folder = ROOT / name
    folder.mkdir(parents=True, exist_ok=True)

    async def clip(text, speed):
        for attempt in range(5):
            try:
                return await word(voice, text, speed, folder)
            except Exception:
                if attempt == 4:
                    raise
                await asyncio.sleep(2 ** attempt)

    letters = [await clip(letter, "-48%") for letter in "BINGO"]
    numbers = []
    for n in range(76):
        numbers.append(await clip(spelling(n), "-12%"))
        if n % 15 == 0:
            print(name, n, flush=True)
    return name, letters, numbers


def encode(data):
    name, letters, numbers = data
    output = ASSETS / DIRECTORIES[name]
    output.mkdir(parents=True, exist_ok=True)
    for n in range(1, 76):
        letter = letters[(n - 1) // 15]
        prefix = (letter, silence(.75))
        first = np.concatenate((*prefix, numbers[n]))
        second = first if n < 60 else np.concatenate((
            *prefix, numbers[n // 10], silence(.35), numbers[n % 10],
        ))
        call = np.concatenate((silence(.15), first, silence(1.4), second, silence(.25)))
        subprocess.run([
            "ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(RATE),
            "-ac", "1", "-i", "pipe:0", "-c:a", "libvorbis", "-q:a", "5",
            str(output / f"{n:02d}.ogg"),
        ], input=call.tobytes(), check=True)
    print(name, "75 Ogg", flush=True)


async def main():
    voices = await asyncio.gather(*(generate(voice) for voice in VOICES))
    await asyncio.gather(*(asyncio.to_thread(encode, data) for data in voices))


if __name__ == "__main__":
    asyncio.run(main())
