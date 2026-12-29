"""Ampliación explícita del catálogo sin reasignar números existentes."""
import json
import random
import subprocess
import sys
from pathlib import Path

root = Path("cartillas")
catalog = root / "catalogo.json"


def validate(cards):
    seen = set()
    for i, card in enumerate(cards):
        name = f"FAB-{i+1:07}"
        rows = card["numeros"]
        if (card["id"] != name or card["imagen"] != f"imagenes/{name}.png"
                or card["lote"] != i//100+1 or len(rows) != 5 or any(len(r)!=5 for r in rows)):
            raise ValueError(name)
        flat = [v for row in rows for v in row]
        key = frozenset(flat) - {0}
        if (flat[12] != 0 or len(key) != 24 or key in seen
                or any((n-1)//15 != j%5 for j,n in enumerate(flat) if j != 12)
                or card["qr"] != "".join(f"{n:02d}" for n in flat)):
            raise ValueError(name)
        seen.add(key)
    return seen


def main(target, zxing):
    data = json.loads(catalog.read_text(encoding="utf8"))
    cards = data["cartillas"]
    seen = validate(cards)
    if not len(cards) <= target <= 9999999:
        raise ValueError(target)
    rng = random.SystemRandom()
    while len(cards) < target:
        columns = [rng.sample(range(1+15*c,16+15*c),5) for c in range(5)]
        columns[2][2] = 0
        rows = list(zip(*columns))
        key = frozenset(v for row in rows for v in row if v)
        if key in seen:
            continue
        seen.add(key)
        name = f"FAB-{len(cards)+1:07}"
        if (root / "imagenes" / (name+".png")).exists():
            raise FileExistsError(name)
        cards.append(dict(id=name, numeros=rows, qr="".join(f"{n:02d}" for row in rows for n in row),
                          imagen=f"imagenes/{name}.png", lote=len(cards)//100+1))
    validate(cards)
    # Reservar las asignaciones antes de dibujar para poder reanudar sin sortear de nuevo.
    temp = catalog.with_suffix(".tmp")
    temp.write_text(json.dumps(data, indent=2)+"\n", encoding="utf8")
    temp.replace(catalog)
    queue = Path("work/cola-cartillas.txt")
    queue.parent.mkdir(exist_ok=True)
    queue.write_text("".join(c["id"]+" "+c["qr"]+"\n" for c in cards))
    subprocess.run(["java","-Xmx768m","-Djava.awt.headless=true","-cp",zxing,
                    "cartillas/herramientas/Cartillas.java",str(queue)], check=True)


if __name__ == "__main__":
    main(int(sys.argv[1]),sys.argv[2])
