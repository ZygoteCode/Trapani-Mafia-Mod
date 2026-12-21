package it.trapanimafia.world.gen;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * What covers the ground of the province where the map says nothing (phase 20 [PV-2]): woods, maquis, pastures, ploughed land, as the satellites saw them in 2021, on cells of
 * sixteen blocks (tools/build_suolo.py from ESA WorldCover). The tiles are inflated the first time they are needed.
 */
public final class Suolo {
	/** In the order of the file. */
	public enum Classe {
		NULLA, BOSCO, MACCHIA, PASCOLO, SEMINATIVO, ABITATO, NUDO, ACQUA, PALUDE
	}

	private static final String[] FILES = {"/data/trapani_mafia/provincia/suolo.tpls", "/data/trapani_mafia/provincia/suolo_pantelleria.tpls"};
	private static final Classe[] CLASSES = Classe.values();

	private static volatile Suolo[] all;

	private final int cell, minX, minZ, cols, rows, tile, across;
	private final byte[][] packed;
	private final AtomicReferenceArray<byte[]> tiles;

	private Suolo(DataInputStream in) throws IOException {
		if (in.readInt() != 0x54504C53 || in.readInt() != 1) { // "TPLS"
			throw new IOException("not a land cover file");
		}
		cell = in.readInt();
		minX = in.readInt();
		minZ = in.readInt();
		cols = in.readInt();
		rows = in.readInt();
		tile = in.readInt();
		across = (cols + tile - 1) / tile;
		packed = new byte[across * ((rows + tile - 1) / tile)][];
		for (int k = 0; k < packed.length; k++) {
			packed[k] = new byte[in.readInt()];
			in.readFully(packed[k]);
		}
		tiles = new AtomicReferenceArray<>(packed.length);
	}

	private static Suolo[] all() {
		Suolo[] a = all;
		if (a == null) {
			synchronized (Suolo.class) {
				if (all == null) {
					java.util.List<Suolo> out = new java.util.ArrayList<>();
					for (String name : FILES) {
						try (InputStream in = Suolo.class.getResourceAsStream(name)) {
							if (in != null) {
								out.add(new Suolo(new DataInputStream(new java.io.BufferedInputStream(in, 1 << 16))));
							}
						} catch (IOException e) {
							throw new IllegalStateException(name, e);
						}
					}
					all = out.toArray(new Suolo[0]);
				}
				a = all;
			}
		}
		return a;
	}

	/** What covers the ground at a block; {@link Classe#NULLA} beyond the province. */
	public static Classe at(int x, int z) {
		for (Suolo s : all()) {
			int c = Math.floorDiv(x - s.minX, s.cell), r = Math.floorDiv(z - s.minZ, s.cell);
			if (c >= 0 && r >= 0 && c < s.cols && r < s.rows) {
				return CLASSES[s.tile(r / s.tile * s.across + c / s.tile)[r % s.tile * s.tile + c % s.tile]];
			}
		}
		return Classe.NULLA;
	}

	private byte[] tile(int k) {
		byte[] t = tiles.get(k);
		if (t == null) {
			t = new byte[tile * tile];
			Inflater inflater = new Inflater();
			try {
				inflater.setInput(packed[k]);
				inflater.inflate(t);
			} catch (DataFormatException e) {
				throw new IllegalStateException("land cover tile " + k, e);
			} finally {
				inflater.end();
			}
			tiles.set(k, t); // twice the same work now and then, never a wrong answer
		}
		return t;
	}
}
