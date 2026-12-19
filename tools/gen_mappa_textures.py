"""Draws the icons of the navigator and of the map (NC-12, NC-13, NC-96).

`python -P -E tools/gen_mappa_textures.py` writes textures/gui/navigatore.png (what to do at the next crossing: twelve cells of 24
pixels) and textures/gui/mappa.png (the kinds of places: cells of 12 pixels) in the client resources of the world feature. Every
shape is drawn eight times larger and brought down, so that slanted lines stay clean. No fonts, no brands: simple signs of our own.
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / 'src/features/world/client/resources/assets/trapani_mafia/textures/gui'
S = 8
WHITE, DARK = (255, 255, 255, 255), (24, 28, 36, 255)


class Cell:
    """One icon: shapes in a square of `n` units, kept as a mask so that a dark edge can go round all of them."""

    def __init__(self, n):
        self.n = n
        self.layers = []

    def line(self, pts, width, colour=WHITE):
        m = Image.new('L', (self.n * S, self.n * S), 0)
        d = ImageDraw.Draw(m)
        p = [(x * S, y * S) for x, y in pts]
        d.line(p, fill=255, width=round(width * S), joint='curve')
        r = width * S / 2
        for x, y in p:
            d.ellipse((x - r, y - r, x + r, y + r), fill=255)
        self.layers.append((m, colour))
        return self

    def poly(self, pts, colour=WHITE):
        m = Image.new('L', (self.n * S, self.n * S), 0)
        ImageDraw.Draw(m).polygon([(x * S, y * S) for x, y in pts], fill=255)
        self.layers.append((m, colour))
        return self

    def disc(self, x, y, r, colour=WHITE):
        m = Image.new('L', (self.n * S, self.n * S), 0)
        ImageDraw.Draw(m).ellipse(((x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S), fill=255)
        self.layers.append((m, colour))
        return self

    def box(self, x0, y0, x1, y1, colour=WHITE):
        return self.poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], colour)

    def ring(self, x, y, r, width, colour=WHITE):
        m = Image.new('L', (self.n * S, self.n * S), 0)
        d = ImageDraw.Draw(m)
        d.ellipse(((x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S), fill=255)
        q = r - width
        d.ellipse(((x - q) * S, (y - q) * S, (x + q) * S, (y + q) * S), fill=0)
        self.layers.append((m, colour))
        return self

    def arrow(self, pts, width, head):
        """A bent line that ends in a point."""
        (ax, ay), (bx, by) = pts[-2], pts[-1]
        a = math.atan2(by - ay, bx - ax)
        base = (bx - math.cos(a) * head, by - math.sin(a) * head)
        self.line(pts[:-1] + [base], width)
        w = head * 0.72
        return self.poly([(bx, by), (base[0] + math.sin(a) * w, base[1] - math.cos(a) * w), (base[0] - math.sin(a) * w, base[1] + math.cos(a) * w)])

    def picture(self, edge):
        n = self.n * S
        out = Image.new('RGBA', (n, n), (0, 0, 0, 0))
        if edge:
            # the dark edge: every shape grown by it, under all of them
            grown = Image.new('L', (n, n), 0)
            r = round(edge * S)
            for m, _ in self.layers:
                for k in range(24):
                    dx, dy = round(math.cos(k * math.pi / 12) * r), round(math.sin(k * math.pi / 12) * r)
                    moved = Image.new('L', (n, n), 0)
                    moved.paste(m, (dx, dy))
                    grown = Image.composite(Image.new('L', (n, n), 255), grown, moved)
            out.paste(DARK, (0, 0), grown)
        for m, colour in self.layers:
            out.paste(colour, (0, 0), m)
        # bring it down without the colour of what is transparent
        small = Image.new('RGBA', (self.n, self.n))
        src = out.load()
        dst = small.load()
        for y in range(self.n):
            for x in range(self.n):
                r = g = b = a = 0
                for v in range(S):
                    for u in range(S):
                        p = src[x * S + u, y * S + v]
                        r += p[0] * p[3]
                        g += p[1] * p[3]
                        b += p[2] * p[3]
                        a += p[3]
                dst[x, y] = (r // a, g // a, b // a, a // (S * S)) if a else (0, 0, 0, 0)
        return small


def mirror(pts):
    return [(24 - x, y) for x, y in pts]


def navigator():
    """The cells: straight, slight left, left, sharp left, slight right, right, sharp right, up, down, arrived, roundabout, turn round."""
    cells = []
    straight = [(12, 21), (12, 2.5)]
    slight = [(14.5, 21), (14.5, 13), (6, 4)]
    left = [(17, 21), (17, 9.5), (2.5, 9.5)]
    sharp = [(17.5, 21), (17.5, 5), (14.5, 4.4), (5.5, 18)]
    for pts in (straight, slight, left, sharp, mirror(slight), mirror(left), mirror(sharp)):
        cells.append(Cell(24).arrow(pts, 4.2, 7.6))
    # steps: up to the right, down to the right, with the arrow above them
    for up in (True, False):
        c = Cell(24)
        steps = [(3, 21), (3, 17), (8.5, 17), (8.5, 13), (14, 13), (14, 9), (20.5, 9), (20.5, 21)]
        if not up:
            steps = mirror(steps)
        c.poly(steps)
        c.arrow([(3.5, 11.5), (12, 3.2)] if up else [(12, 3.2), (20.2, 11.2)], 2.6, 5)
        cells.append(c)
    flag = Cell(24).line([(6.5, 21.5), (6.5, 3)], 2.4)
    flag.poly([(7.6, 3), (20.5, 6.6), (7.6, 11.6)], (229, 57, 53, 255))
    cells.append(flag)
    ring = Cell(24).ring(12, 11, 6.2, 2.6)
    ring.line([(12, 22), (12, 18)], 3)
    ring.arrow([(17, 6.6), (21.6, 1.8)], 2.4, 5)
    cells.append(ring)
    back = Cell(24).arrow([(17.5, 21), (17.5, 8), (15.5, 4.6), (11.5, 3.4), (7.8, 4.8), (6, 8), (6, 19.5)], 4, 7.2)
    cells.append(back)
    sheet = Image.new('RGBA', (24 * 12, 24))
    for i, c in enumerate(cells):
        sheet.paste(c.picture(1.5), (24 * i, 0))
    return sheet


def places():
    """White signs of 12 pixels for the lists and for the map, in the order of PlaceIcon."""
    c = []
    c.append(Cell(12).poly([(6, 0.6), (7.6, 4.4), (11.6, 4.6), (8.4, 7.2), (9.6, 11.2), (6, 8.9), (2.4, 11.2), (3.6, 7.2), (0.4, 4.6), (4.4, 4.4)]))  # star: the Atlante
    cup = Cell(12).poly([(1.6, 3), (8.6, 3), (8, 9.4), (2.2, 9.4)])
    cup.ring(8.8, 5.6, 2.2, 0.9).line([(1, 10.8), (9.4, 10.8)], 1)
    c.append(cup)  # cup: bars and tables
    bag = Cell(12).box(1.8, 4, 10.2, 11.2)
    bag.ring(6, 4.2, 2.8, 1)
    c.append(bag)  # bag: shops
    c.append(Cell(12).box(4.4, 1, 7.6, 11).box(1, 4.4, 11, 7.6))  # cross: health
    office = Cell(12).poly([(6, 0.8), (11.4, 4), (0.6, 4)])
    for x in (1.6, 5.1, 8.6):
        office.box(x, 4.8, x + 1.8, 9.6)
    office.box(0.8, 10, 11.2, 11.4)
    c.append(office)  # columns: offices
    bus = Cell(12).box(1.4, 1.6, 10.6, 9.4).box(2.4, 2.8, 9.6, 5.8, (70, 90, 130, 255))
    bus.disc(3.4, 10, 1.3).disc(8.6, 10, 1.3)
    c.append(bus)  # bus: stops and stations
    bed = Cell(12).line([(1.4, 2), (1.4, 10.6)], 1.2).box(1.4, 6, 11, 8.8).line([(10.6, 7), (10.6, 10.6)], 1.2).disc(3.8, 4.6, 1.3)
    c.append(bed)  # bed: where one sleeps
    heart = Cell(12).disc(3.7, 4.1, 2.6).disc(8.3, 4.1, 2.6).poly([(1.4, 5.2), (10.6, 5.2), (6, 11)])
    c.append(heart)  # heart: the favourites
    clock = Cell(12).ring(6, 6, 5.2, 1.2).line([(6, 2.9), (6, 6), (8.4, 7.4)], 1)
    c.append(clock)  # clock: open now
    road = Cell(12).poly([(4.4, 0.8), (7.6, 0.8), (11, 11.2), (1, 11.2)])
    for y in (1.6, 4.6, 8.2):
        road.box(5.6, y, 6.4, y + 1.8, (90, 100, 110, 255))
    c.append(road)  # street: streets, squares, quarters
    pin = Cell(12).disc(6, 4.4, 3.6).poly([(3, 6.2), (9, 6.2), (6, 11.4)]).disc(6, 4.4, 1.4, (60, 66, 76, 255))
    c.append(pin)  # pin: a point of the map
    glass = Cell(12).ring(4.9, 4.9, 4.1, 1.3).line([(8, 8), (10.8, 10.8)], 1.6)
    c.append(glass)  # lens: finding
    sheet = Image.new('RGBA', (12 * len(c), 12))
    for i, cell in enumerate(c):
        sheet.paste(cell.picture(0), (12 * i, 0))
    return sheet


if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    navigator().save(OUT / 'navigatore.png')
    places().save(OUT / 'mappa.png')
    print('navigatore.png and mappa.png written in', OUT.relative_to(ROOT))
