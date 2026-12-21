#!/usr/bin/env python3
"""
Reads the shapefiles of the Regione Siciliana straight from their zip archives, only the part inside a box and only the columns asked for: the archives cover the whole
island and nobody wants them unpacked. Points, lines and polygons; the attributes as text.

    from shapefile import Layer
    for attributes, parts in Layer("G_Vegetazione.zip", "CTR_G_Vegetazione_1_A").inside((e0, n0, e1, n1), ("CODICE", "DESCRIZION")): ...
"""
import struct
import zipfile

import numpy as np


class Layer:
    def __init__(self, archive, name):
        with zipfile.ZipFile(archive) as z:
            names = {n.lower(): n for n in z.namelist()}
            self.shp = z.read(names[name.lower() + ".shp"])
            dbf = z.read(names[name.lower() + ".dbf"])
            shx = z.read(names[name.lower() + ".shx"])
            code = names.get(name.lower() + ".cpg")
            self.encoding = (z.read(code).decode("ascii", "ignore").strip() or "latin-1") if code else "latin-1"
        self.offsets = np.frombuffer(shx, dtype=">i4", offset=100).reshape(-1, 2)[:, 0].astype(np.int64) * 2
        self.kind = struct.unpack("<i", self.shp[32:36])[0] % 10  # 1 points, 3 lines, 5 polygons; the measured and the high ones are the same with more at the end
        count, head, self.length = struct.unpack("<IHH", dbf[4:12])
        self.fields, at, start = {}, 32, 1
        while dbf[at] != 0x0D:
            field = dbf[at:at + 11].split(b"\0")[0].decode("ascii")
            self.fields[field] = (start, dbf[at + 16])
            start += dbf[at + 16]
            at += 32
        self.rows = memoryview(dbf)[head:head + count * self.length]
        self.raw = np.frombuffer(self.shp, dtype=np.uint8)

    def _doubles(self, which, at, n):
        """n doubles of every record, {@code at} bytes after its head."""
        index = (self.offsets[which] + 8 + at)[:, None] + np.arange(8 * n)[None, :]
        return self.raw[index].copy().view("<f8")

    def boxes(self):
        every = np.arange(len(self.offsets))
        types = self.raw[self.offsets + 8]  # the first byte of the type is enough: they are all small numbers
        out = np.full((len(every), 4), np.nan)
        some = every[types != 0]
        if len(some):
            if self.kind == 1:
                p = self._doubles(some, 4, 2)
                out[some] = np.concatenate((p, p), axis=1)
            else:
                out[some] = self._doubles(some, 4, 4)
        return out

    def text(self, row, field):
        start, length = self.fields[field]
        at = row * self.length + start
        return bytes(self.rows[at:at + length]).decode(self.encoding, "replace").strip()

    def inside(self, box, fields):
        b = self.boxes()
        hit = np.nonzero((b[:, 0] <= box[2]) & (b[:, 2] >= box[0]) & (b[:, 1] <= box[3]) & (b[:, 3] >= box[1]))[0]
        for row in hit:
            at = int(self.offsets[row]) + 8
            values = [self.text(row, f) for f in fields]
            if self.kind == 1:
                yield values, [np.frombuffer(self.shp, "<f8", 2, at + 4).reshape(1, 2)]
                continue
            parts, points = struct.unpack("<ii", self.shp[at + 36:at + 44])
            starts = list(np.frombuffer(self.shp, "<i4", parts, at + 44)) + [points]
            xy = np.frombuffer(self.shp, "<f8", points * 2, at + 44 + 4 * parts).reshape(-1, 2)
            yield values, [xy[starts[k]:starts[k + 1]] for k in range(parts)]
