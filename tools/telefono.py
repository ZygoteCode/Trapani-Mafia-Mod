#!/usr/bin/env python3
"""
The phone of the mod without the game, at its own measures (PhoneScreen: 200 by 340, the content 172 wide) and with the letters of the game, read from the client the
build has downloaded: for the previews of the apps. The drawing calls have the names of the ones of the game (fill, text, centeredText, wrap), so that the code of an
app is copied almost as it is. A page longer than the screen is shown scrolled, or whole on a longer phone.

Used by the tools preview_*.py of the apps:

    phone = Telefono("Provincia", 0xFF3E6B8A)
    phone.pagina(lambda g, x, y, w: ...)        # returns the y it has come to
    phone.salva("out.png")
    affianca("three.png", [a, b, c], "caption")
"""
import io
import json
import os
import re
import zipfile

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.join(os.path.expanduser("~"), ".gradle", "caches", "fabric-loom", "26.4", "minecraft-client.jar")
W, H = 200, 340
SCALE = 3


def argb(c):
    return c >> 16 & 255, c >> 8 & 255, c & 255, c >> 24 & 255


class Lettere:
    """The bitmap letters of the game: for each its picture and how far the next one is."""
    one = None

    def __init__(self):
        self.glyphs = {" ": (None, 4, 0)}
        with zipfile.ZipFile(JAR) as z:
            providers = json.loads(z.read("assets/minecraft/font/include/default.json"))["providers"]
            for p in providers:
                if p["type"] != "bitmap":
                    continue
                name = p["file"].split(":")[-1]
                sheet = Image.open(io.BytesIO(z.read("assets/minecraft/textures/" + name))).convert("RGBA")
                rows = p["chars"]
                cw, ch = sheet.width // len(rows[0]), sheet.height // len(rows)
                tall = p.get("height", 8)
                for r, row in enumerate(rows):
                    for c, letter in enumerate(row):
                        if letter in ("\0", " ") or letter in self.glyphs:
                            continue
                        cell = sheet.crop((c * cw, r * ch, (c + 1) * cw, (r + 1) * ch)).getchannel("A").point(lambda v: 255 if v > 0 else 0)
                        box = cell.getbbox()
                        wide = 0 if box is None else box[2]
                        if tall != ch:
                            wide = int(0.5 + wide * tall / ch)
                            cell = cell.resize((max(1, cw * tall // ch), tall), Image.NEAREST)
                        self.glyphs[letter] = (cell, wide + 1, 7 - p["ascent"])

    @classmethod
    def get(cls):
        if cls.one is None:
            cls.one = cls()
        return cls.one


class Grafica:
    """What the game calls GuiGraphicsExtractor, on a picture."""

    def __init__(self, w, h, back=0xFFF4F1EA):
        self.img = Image.new("RGBA", (w, h), argb(back))
        self.clip = None

    def fill(self, x0, y0, x1, y1, colour):
        x0, y0, x1, y1 = (int(v) for v in (x0, y0, x1, y1))
        if self.clip:
            x0, y0, x1, y1 = max(x0, self.clip[0]), max(y0, self.clip[1]), min(x1, self.clip[2]), min(y1, self.clip[3])
        if x1 <= x0 or y1 <= y0:
            return
        r, g, b, a = argb(colour)
        patch = Image.new("RGBA", (x1 - x0, y1 - y0), (r, g, b, a))
        self.img.alpha_composite(patch, (max(0, x0), max(0, y0))) if x0 >= 0 and y0 >= 0 else None

    def outline(self, x, y, w, h, colour):
        self.fill(x, y, x + w, y + 1, colour)
        self.fill(x, y + h - 1, x + w, y + h, colour)
        self.fill(x, y, x + 1, y + h, colour)
        self.fill(x + w - 1, y, x + w, y + h, colour)

    def width(self, text, bold=False):
        glyphs = Lettere.get().glyphs
        return sum(glyphs.get(c, glyphs["?"])[1] + (1 if bold else 0) for c in text)

    def text(self, text, x, y, colour, bold=False, italic=False, underline=False):
        glyphs = Lettere.get().glyphs
        r, g, b, a = argb(colour)
        x, y, start = int(x), int(y), int(x)
        for c in text:
            cell, wide, down = glyphs.get(c, glyphs["?"])
            if cell is not None:
                for k in range(2 if bold else 1):
                    self.stamp(cell, x + k, y + down, (r, g, b, a), italic)
            x += wide + (1 if bold else 0)
        if underline:
            self.fill(start - 1, y + 8, x, y + 9, colour)
        return x

    def stamp(self, cell, x, y, colour, italic):
        for row in range(cell.height):
            strip = cell.crop((0, row, cell.width, row + 1))
            if strip.getbbox() is None:
                continue
            lean = round((3.5 - row) * 0.25) if italic else 0
            px, py = x + lean, y + row
            if self.clip and not (self.clip[1] <= py < self.clip[3]):
                continue
            if 0 <= py < self.img.height and px >= 0:
                patch = Image.new("RGBA", (cell.width, 1), colour)
                patch.putalpha(strip)
                self.img.alpha_composite(patch, (px, py)) if px + cell.width <= self.img.width else None

    def centered(self, text, cx, y, colour, bold=False):
        self.text(text, cx - self.width(text, bold) // 2, y, colour, bold)

    def split(self, text, w, bold=False):
        out, line = [], ""
        for word in text.split(" "):
            test = word if not line else line + " " + word
            if self.width(test, bold) <= w or not line:
                line = test
            else:
                out.append(line)
                line = word
        out.append(line)
        return out

    def wrap(self, text, x, y, w, colour, bold=False, italic=False, underline=False):
        """Lines ten pixels apart, as every app does; returns where the next one goes. A text is a string, or pieces (string, bold) one after the other."""
        if not isinstance(text, str):
            return self.pieces(text, x, y, w, colour)
        for line in self.split(text, w, bold):
            self.text(line, x, y, colour, bold, italic, underline)
            y += 10
        return y

    def pieces(self, pieces, x, y, w, colour):
        words = [(word, bold) for text, bold in pieces for word in re.findall(r"\S+\s*", text)]
        at = x
        for word, bold in words:
            if at > x and at + self.width(word.rstrip(), bold) > x + w:
                at, y = x, y + 10
            at = self.text(word, at, y, colour, bold)
        return y + 10

    def paste(self, picture, x, y, w, h):
        self.img.alpha_composite(picture.convert("RGBA").resize((int(w), int(h)), Image.LANCZOS), (int(x), int(y)))


class Telefono:
    """A phone with an app open. {@code lungo}: the whole page on a phone as long as it takes."""

    def __init__(self, titolo, colore, ora="10:24", lungo=False):
        self.titolo, self.colore, self.ora, self.lungo = titolo, colore, ora, lungo
        self.img = None

    def pagina(self, draw, scroll=0):
        page = Grafica(W, 2400)
        end = draw(page, 14, 48, W - 28)
        tall = max(H, end + 34) if self.lungo else H
        g = Grafica(W, tall, 0)
        g.fill(3, 0, W - 3, tall, 0xFF14171D)
        g.fill(0, 3, W, tall - 3, 0xFF14171D)
        g.fill(1, 1, W - 1, tall - 1, 0xFF14171D)
        g.fill(4, 4, W - 4, tall - 4, 0xFF2B3038)
        g.fill(10, 10, W - 10, tall - 26, 0xFFF4F1EA)
        g.text(self.ora, 16, 14, 0xFF20242B)
        g.text("Trinacria", W - 10 - g.width("Trinacria") - 26, 14, 0xFF20242B)
        g.fill(W - 30, 15, W - 16, 21, 0xFF20242B)
        g.fill(W - 16, 17, W - 14, 19, 0xFF20242B)
        body = page.img.crop((10, 44 + scroll, W - 10, 44 + scroll + tall - 26 - 44))
        g.img.paste(body, (10, 44))
        g.fill(10, 26, W - 10, 44, self.colore)
        g.text("‹", 16, 31, 0xFFFFFFFF)
        g.text(self.titolo, 26, 31, 0xFFFFFFFF)
        g.fill(W // 2 - 24, tall - 14, W // 2 + 24, tall - 11, 0xFF6A7380)
        self.img = g.img
        return end - 48

    def grande(self):
        return self.img.resize((self.img.width * SCALE, self.img.height * SCALE), Image.NEAREST)

    def salva(self, out):
        self.grande().save(out)
        print(out)


def affianca(out, phones, nota="", sfondo=(58, 74, 86), titolo=""):
    """Phones side by side on a plain ground, with a line below that says what they are."""
    pics = [p.grande() if isinstance(p, Telefono) else p for p in phones]
    gap = 40
    w, h = sum(p.width for p in pics) + gap * (len(pics) + 1), max(p.height for p in pics) + gap * 2 + (26 if nota else 0) + (44 if titolo else 0)
    img = Image.new("RGB", (w, h), sfondo)
    d = ImageDraw.Draw(img)
    x, y = gap, gap + (44 if titolo else 0)
    if titolo:
        d.text((gap, 26), titolo, fill=(238, 232, 214), font=ImageFont.truetype("C:/Windows/Fonts/georgiab.ttf", 30))
    for p in pics:
        d.rounded_rectangle((x + 8, y + 10, x + p.width + 8, y + p.height + 10), 12, fill=tuple(int(c * 0.72) for c in sfondo))
        img.paste(p, (x, y), p)
        x += p.width + gap
    if nota:
        d.text((gap, h - 38), nota, fill=(206, 212, 216), font=ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 16))
    os.makedirs(os.path.dirname(os.path.abspath(out)), exist_ok=True)
    img.save(out)
    print(out, img.size)
