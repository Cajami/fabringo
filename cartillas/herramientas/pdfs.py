"""Construye ambos formatos A4 desde los PNG sin remuestreo ni compresión JPEG."""
import json
from pathlib import Path

from PIL import Image
from reportlab import rl_config
from reportlab.lib.pagesizes import A4
from reportlab.lib.units import mm
from reportlab.lib.utils import ImageReader
from reportlab.pdfgen.canvas import Canvas

from catalogo import root, catalog, validate

rl_config.useA85 = False


def regions():
    # Las divisiones pasan por los espacios blancos. ReportLab reutiliza
    # las imágenes idénticas (cabecera, casillas, firma) dentro de cada PDF.
    yield 0, 0, 2000, 900
    xs = [0, 455, 829, 1203, 1577, 2000]
    ys = [900, 1228, 1570, 1960, 2308, 2636]
    for top, bottom in zip(ys, ys[1:]):
        for left, right in zip(xs, xs[1:]):
            yield left, top, right, bottom
    yield 0, 2636, 2000, 2800


def draw_card(c, img, count, slot):
    width = 120 if count == 2 else 93
    height = width * 1.4
    dx, dy = (148.5, 210) if count == 2 else (105, 148.5)
    x = (slot % 2 + .5)*dx - width/2
    y = (count//2 - slot//2 - .5)*dy - height/2
    c.saveState()
    c.translate(x, y)
    c.scale(width/2000, width/2000)
    for l, t, r, b in regions():
        c.drawImage(ImageReader(img.crop((l, t, r, b))), l, 2800-b, r-l, b-t)
    c.restoreState()
    c.setLineWidth(.16)
    c.setStrokeGray(.45)
    if count == 2:
        for a, s in [(x-3,-1),(x+width+3,1)]:
            for b, t in [(y-3,-1),(y+height+3,1)]:
                c.line(a+s,b,a+s*6,b)
                c.line(a,b+t,a,b+t*6)
    else:
        # Márgenes estrechos en A4 vertical. Las guías exteriores se alinean
        # con las cuatro piezas y mantienen 3 mm de blanco tras el corte.
        c.setDash(1.5, 1.6)
        for a in (x-3, x+width+3):
            c.line(a, y-3, a, y+height+3)
        for b in (y-3, y+height+3):
            c.line(x-3, b, x+width+3, b)
        c.setDash()


def build(batch):
    name = f"Fabringo-{batch[0]['id'][4:]}-{batch[-1]['id'][4:]}"
    outputs = {}
    for n in (2, 4):
        path = root / 'pdfs' / f'{n}-por-hoja' / (name+'.pdf')
        path.parent.mkdir(exist_ok=True, parents=True)
        c = Canvas(str(path.with_suffix('.tmp')), pagesize=A4[::-1] if n==2 else A4,
                   invariant=1, pageCompression=1)
        c.setTitle(f"{name} | {n} por hoja")
        c.setAuthor('Fabringo')
        outputs[n] = (c, path)
    for index, card in enumerate(batch):
        with Image.open(root / card['imagen']) as img:
            if img.size != (2000,2800) or img.mode != 'RGB':
                raise ValueError(card['id'])
            for n, (c, _) in outputs.items():
                if index % n == 0:
                    c.scale(mm, mm)
                draw_card(c, img, n, index % n)
                if index % n == n-1:
                    if n == 2:
                        c.setDash(2,1.5)
                        c.line(148.5,7,148.5,203)
                    c.showPage()
    for c, path in outputs.values():
        c.save()
        path.with_suffix('.tmp').replace(path)
        print(path, path.stat().st_size, flush=True)


if __name__ == '__main__':
    cards = json.loads(catalog.read_text(encoding='utf8'))['cartillas']
    validate(cards)
    if len(cards) % 100:
        raise ValueError('Solo se exportan lotes completos de 100')
    for start in range(0,len(cards),100):
        build(cards[start:start+100])
