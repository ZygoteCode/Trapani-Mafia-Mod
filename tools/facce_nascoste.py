"""Toglie dai modelli dei blocchi le facce che nessuno puo' vedere (fase 33, [NC2-30]).

Una faccia va via quando un altro pezzo dello stesso modello, dritto e tutto pieno, la copre intera: sotto un barattolo appoggiato, tra due assi, dietro
un pannello. Quella che sta proprio sul bordo del blocco resta, ma con scritto «cullface»: il gioco non la disegna quando accanto c'e' un muro. Se invece il pezzo
sporge dal blocco (lo stipite di una finestra, un davanzale) quel lato si vede, e il gioco, che lo trova piatto e sul bordo, gli da' la luce del cubo accanto: con
un muro li', nero. Girato di due centesimi di grado intorno alla sua fronte non e' piu' piatto, e prende la luce sua. La fronte (il nord) resta com'e'.

    python -X utf8 tools/facce_nascoste.py          riscrive i modelli che ne hanno
    python -X utf8 tools/facce_nascoste.py conta    dice solo quante sono
"""
import functools
import glob
import json
import os
import re
import sys

from PIL import Image

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSE = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}
E = 1e-4
GIRO = 0.02
# quello che sta attaccato a un muro: solo li' un lato che sporge puo' restare al buio
AL_MURO = re.compile(r"(finestra|portafinestra|monofora|bifora|trifora|loggia|portale|portone|balcone|marcapiano|arco|colonne|rilievo|cornic|insegna|lanterna_braccio|bottega_aperta|vetrina|rosone"
                     r"|persiana|tenda_perline|targa|cassetta_lettere|cassetta_postale|albo_pretorio|tabella|edicola_votiva)(_|$)")


@functools.lru_cache(maxsize=None)
def cartelle():
    return glob.glob(os.path.join(HERE, "src/features/*/*/resources/assets"))


@functools.lru_cache(maxsize=None)
def opaca(nome):
    """Se una tessitura e' tutta piena; quelle del gioco, che qui non ci sono, si danno per bucate."""
    spazio, _, via = nome.rpartition(":")
    for c in cartelle():
        f = os.path.join(c, spazio or "minecraft", "textures", via + ".png")
        if os.path.exists(f):
            im = Image.open(f)
            return im.mode in ("RGB", "L") and "transparency" not in im.info or im.convert("RGBA").getchannel("A").getextrema()[0] == 255
    return False


def genitori(m, visti=None):
    """Le tessiture di un modello, con quelle che prende da chi lo precede."""
    tex, p = {}, m.get("parent", "")
    if p.startswith("trapani_mafia:"):
        for c in cartelle():
            f = os.path.join(c, "trapani_mafia", "models", p.split(":", 1)[1] + ".json")
            if os.path.exists(f):
                tex = genitori(leggi(f))
                break
    return {**tex, **m.get("textures", {})}


@functools.lru_cache(maxsize=None)
def testo(f):
    with open(f, encoding="utf-8", newline="") as h:
        return h.read()


def leggi(f):
    return json.loads(testo(f))


def risolvi(tex, nome):
    for _ in range(8):
        if not isinstance(nome, str) or not nome.startswith("#"):
            break
        nome = tex.get(nome[1:])
    return nome.get("sprite") if isinstance(nome, dict) else nome


def pieno(e, tex):
    """Un pezzo che copre davvero: dritto, con uno spessore, e nessuna tessitura bucata. Le facce che non ha sono gia' state tolte perche' non si vedevano."""
    if "rotation" in e or len(e.get("faces", {})) < 3 or min(b - a for a, b in zip(e["from"], e["to"])) < 0.05:
        return False
    return all(isinstance(t := risolvi(tex, f["texture"]), str) and opaca(t) for f in e["faces"].values())


def guarda(m, oggetto=False):
    """Da togliere {(pezzo, faccia)}, da segnare con il lato {(pezzo, faccia)}, e i pezzi da girare appena {pezzo}."""
    pezzi = m.get("elements") or []
    tex = genitori(m)
    piene = [pieno(e, tex) for e in pezzi]
    via, bordo, sporge = set(), set(), set()
    for i, e in enumerate(pezzi):
        if "rotation" in e:
            continue
        a, b = e["from"], e["to"]
        for lato, faccia in e.get("faces", {}).items():
            asse, su = ASSE[lato]
            u, v = [k for k in range(3) if k != asse]
            if b[u] - a[u] < E or b[v] - a[v] < E:
                via.add((i, lato))
                continue
            dove = b[asse] if su else a[asse]
            coperta = False
            for j, o in enumerate(pezzi):
                if j == i or not piene[j]:
                    continue
                c, d = o["from"], o["to"]
                if c[u] <= a[u] + E and d[u] >= b[u] - E and c[v] <= a[v] + E and d[v] >= b[v] - E and (c[asse] - E <= dove < d[asse] - E if su else c[asse] + E < dove <= d[asse] + E):
                    coperta = True
                    break
            if coperta:
                via.add((i, lato))
            elif abs(dove - (16 if su else 0)) < E and "cullface" not in faccia and min(a[u], a[v]) > -E and max(b[u], b[v]) < 16 + E:
                bordo.add((i, lato))
            elif asse != 2 and (dove > 16 - E if su else dove < E) and "cullface" not in faccia and b[1 - asse] - a[1 - asse] > 0.05:
                sporge.add(i)
    return via, bordo, set() if oggetto else sporge


def giro(e):
    """Appena girato intorno al suo mezzo, sull'asse che guarda la via."""
    return {"origin": [round((a + b) / 2, 3) for a, b in zip(e["from"], e["to"])], "axis": "z", "angle": GIRO}


def pezzo_di(m, i):
    return m["elements"][i]


def pulisci(m, via, bordo, sporge):
    out = []
    for i, e in enumerate(m["elements"]):
        e = {**e, "rotation": giro(e)} if i in sporge else e
        facce = {}
        for lato, f in e.get("faces", {}).items():
            if (i, lato) in via:
                continue
            facce[lato] = {**f, "cullface": lato} if (i, lato) in bordo else f
        if facce:
            out.append({**e, "faces": facce})
    return {**m, "elements": out}


LETTORE = json.JSONDecoder()


def salta(s, i):
    """Dal posto i, dopo gli spazi."""
    while s[i] in " \t\r\n":
        i += 1
    return i


def voci(s, i):
    """Le voci di un oggetto o di una lista che comincia in i: [(nome o numero, inizio, inizio del valore, fine)], e dove finisce tutto."""
    chiude, out, n = "}" if s[i] == "{" else "]", [], 0
    i = salta(s, i + 1)
    while s[i] != chiude:
        da, nome = i, n
        if chiude == "}":
            nome, i = LETTORE.raw_decode(s, i)
            i = salta(s, salta(s, i) + 1)
        valore = i
        _, i = LETTORE.raw_decode(s, i)
        out.append((nome, da, valore, i))
        n += 1
        i = salta(s, i)
        if s[i] == ",":
            i = salta(s, i + 1)
    return out, i


def togli(tagli, tutte, quali):
    """Le voci da togliere da un elenco, ognuna con la sua virgola."""
    restano = [k for k in range(len(tutte)) if k not in quali]
    for k in quali:
        if k + 1 < len(tutte) and any(r > k for r in restano):
            tagli.append((tutte[k][1], tutte[k + 1][1], ""))
        elif restano:
            prima = max(r for r in range(len(tutte)) if r < k)
            tagli.append((tutte[prima][3], tutte[k][3], ""))


def scrivi(f, m, prima, oggetto):
    """Tocca solo le facce che cambiano: il resto del file resta scritto com'era."""
    via, bordo, sporge = guarda(m, oggetto)
    tagli = []
    alto, _ = voci(prima, salta(prima, 0))
    pezzi, _ = voci(prima, next(v for n, _, v, _ in alto if n == "elements"))
    vuoti = []
    for i, _, dove, _ in pezzi:
        campi, _ = voci(prima, dove)
        if i in sporge:
            _, da, _, fine = next(c for c in campi if c[0] == "to")
            spazio = prima[prima.rindex(",", 0, da) + 1:da]
            tagli.append((fine, fine, "," + spazio + '"rotation": ' + json.dumps(giro(pezzo_di(m, i)))))
        inizio = next((v for n, _, v, _ in campi if n == "faces"), None)
        if inizio is None:
            continue
        facce, _ = voci(prima, inizio)
        fuori = [k for k, x in enumerate(facce) if (i, x[0]) in via]
        if len(fuori) == len(facce):
            vuoti.append(i)
            continue
        togli(tagli, facce, fuori)
        for lato, _, v, fine in facce:
            if (i, lato) in bordo:
                righe, _ = voci(prima, v)
                ultimo = righe[-1]
                spazio = prima[righe[-2][3] + 1:ultimo[1]] if len(righe) > 1 else " " if ": " in prima[v:fine] else ""
                punti = prima[ultimo[1]:ultimo[2]].split('"')[-1]
                tagli.append((ultimo[3], ultimo[3], "," + spazio + '"cullface"' + punti + json.dumps(lato)))
    togli(tagli, pezzi, vuoti)
    s = prima
    for da, a, nuovo in sorted(tagli, reverse=True):
        s = s[:da] + nuovo + s[a:]
    if json.loads(s) != pulisci(m, via, bordo, sporge):
        raise SystemExit("non torna: " + f)
    with open(f, "w", encoding="utf-8", newline="") as h:
        h.write(s)


def main():
    conta = "conta" in sys.argv[1:]
    n = tolte = segnate = tirate = file = 0
    peggio = []
    for c in cartelle():
        for f in glob.glob(os.path.join(c, "trapani_mafia/models/block/**/*.json"), recursive=True):
            m = leggi(f)
            if not m.get("elements"):
                continue
            nome = os.path.basename(f)[:-5]
            oggetto = nome.endswith("_inventario") or not AL_MURO.match(nome)
            via, bordo, sporge = guarda(m, oggetto)
            n += sum(len(e.get("faces", {})) for e in m["elements"])
            tolte += len(via)
            segnate += len(bordo)
            tirate += len(sporge)
            if via or bordo or sporge:
                file += 1
                peggio.append((len(via), len(bordo), len(sporge), os.path.basename(f)))
                if not conta:
                    scrivi(f, m, testo(f), oggetto)
    peggio.sort(reverse=True)
    print(f"facce {n}, da togliere {tolte}, sul bordo senza lato {segnate}, pezzi che sporgono {tirate}, in {file} modelli" + ("" if conta else ": fatto"))
    print(peggio[:12])


if __name__ == "__main__":
    main()
