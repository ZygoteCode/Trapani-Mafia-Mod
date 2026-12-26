package it.trapanimafia.forze;

import it.trapanimafia.forze.Quesiti.Domanda;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.world.live.mare.Navigazione;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The questions of the sea (phase 28 [FA-39, FA-40]): how deep it is under the arrow, on the paper of the echo sounder; which way an island is from the bridge; whether a fish is as long as the law wants. Pure.
 */
final class QuesitiMare {
	/** A fish, how long it must be at least, in centimetres (Regulation (EU) 2019/1241, annex IX, part A, as adopted: to be looked at again for the changes that came after), its colour on the ruler. */
	record Pesce(String id, int minimo, int tinta) {
	}

	static final List<Pesce> PESCI = List.of(new Pesce("triglia", 11, 0xD9694F), new Pesce("sardina", 11, 0x7F98A8), new Pesce("acciuga", 9, 0x6F8896), new Pesce("nasello", 20, 0xA9A39A), new Pesce("orata", 20, 0xB4B8A8), new Pesce("spigola", 25, 0x9AA6AC),
			new Pesce("sugarello", 15, 0x7E9488), new Pesce("pagello", 15, 0xE09A8C), new Pesce("sogliola", 20, 0xA88E66));

	private QuesitiMare() {
	}

	private static Component t(String key, Object... args) {
		return Quesiti.t(key, args);
	}

	static Domanda di(Serie s, long seed, int n, SplittableRandom rng) {
		return switch (s) {
			case FONDALE -> fondale(rng);
			case ORIZZONTE -> orizzonte(seed, n, rng);
			case PESCA -> pesca(seed, n, rng);
			default -> throw new IllegalArgumentException(s.name());
		};
	}

	/** The strip of the echo sounder: the scale on the left, the bottom as a line of hills, an arrow over a place. */
	private static Domanda fondale(SplittableRandom rng) {
		int[] deep = new int[17];
		double a = rng.nextDouble() * 6, b = rng.nextDouble() * 6;
		for (int k = 0; k < deep.length; k++) {
			deep[k] = Math.clamp((int) Math.round(24 + 10 * Math.sin(k * 0.45 + a) + 5 * Math.sin(k * 1.1 + b)), 6, 38);
		}
		int at = 3 + rng.nextInt(12), right = Math.round(deep[at] / 2f) * 2;
		deep[at] = right;
		Disegno d = new Disegno(64);
		d.pieno(24, 4, 180, 60, 0xF4F0DE);
		for (int m = 0; m <= 40; m += 10) {
			int y = y(m);
			d.linea(0xC9BFA0, 24, y, 180, y).scritta(12, Math.min(54, y - 3), Integer.toString(m), 0x3A4650);
		}
		int[] ground = new int[deep.length * 2 + 4];
		for (int k = 0; k < deep.length; k++) {
			ground[2 * k] = x(k);
			ground[2 * k + 1] = y(deep[k]);
		}
		ground[ground.length - 4] = 180;
		ground[ground.length - 3] = 60;
		ground[ground.length - 2] = 24;
		ground[ground.length - 1] = 60;
		d.poligono(0x6E5A3C, ground);
		int px = x(at);
		d.pieno(px - 1, 0, px + 2, 12, 0xC2392E).pieno(px - 4, 9, px + 5, 12, 0xC2392E).pieno(px - 2, 12, px + 3, 15, 0xC2392E);
		List<Integer> all = new ArrayList<>(List.of(right));
		for (int off : rng.nextBoolean() ? new int[] {8, -8, 14} : new int[] {-10, 10, -16}) {
			if (all.size() < 3 && right + off >= 4 && right + off <= 40) {
				all.add(right + off);
			}
		}
		for (int off = 6; all.size() < 3; off += 6) {
			if (!all.contains(right + off) && right + off <= 46) {
				all.add(right + off);
			}
		}
		return QuesitiCivili.giro(List.of(t("fondale")), d, all.stream().map(m -> t("fondale.metri", m)).toList(), rng.nextInt(3));
	}

	private static int x(int k) {
		return 24 + Math.round(k * 156 / 16f);
	}

	private static int y(int metres) {
		return 6 + Math.round(metres * 50 / 40f);
	}

	/** From the bridge of the ship at the quay: which way one looks for a place. */
	private static Domanda orizzonte(long seed, int n, SplittableRandom rng) {
		NaveInPorto.Meta to = NaveInPorto.mete().get(Quesiti.pesca(NaveInPorto.mete().size(), seed, n));
		int way = QuesitiCivili.verso(to.x() - Navigazione.ZEFIRA.x(), to.z() - Navigazione.ZEFIRA.z());
		int[] off = rng.nextBoolean() ? new int[] {0, 3, 5} : new int[] {0, 2, 6};
		Disegno d = new Disegno(64);
		// a rose of the winds, with the ship in its middle, her bow to the east
		d.pieno(62, 4, 118, 60, 0xF4F0DE).cornice(62, 4, 118, 60, 0x3A4650);
		d.linea(0xB9AE8C, 90, 10, 90, 54).linea(0xB9AE8C, 68, 32, 112, 32).linea(0xD6CCAC, 74, 16, 106, 48).linea(0xD6CCAC, 106, 16, 74, 48);
		d.scritta(90, 6, "N", 0xC2392E).scritta(114, 29, "E", 0x3A4650).scritta(90, 51, "S", 0x3A4650).scritta(66, 29, "O", 0x3A4650);
		d.poligono(0x50606C, 80, 29, 96, 29, 102, 32, 96, 35, 80, 35);
		return QuesitiCivili.giro(List.of(t("orizzonte", t("mare." + to.id()))), d, java.util.Arrays.stream(off).mapToObj(o -> t("verso." + (way + o) % 8)).toList(), rng.nextInt(3));
	}

	/** A fish on the ruler: long enough to be sold, or not. */
	private static Domanda pesca(long seed, int n, SplittableRandom rng) {
		Pesce f = PESCI.get(Quesiti.pesca(PESCI.size(), seed, n));
		boolean small = rng.nextBoolean();
		int cm = small ? f.minimo - 1 - rng.nextInt(Math.max(2, f.minimo / 4)) : f.minimo + rng.nextInt(6);
		Disegno d = new Disegno(64);
		int zero = 14, per = 5; // a centimetre is five units, thirty-two of them on the ruler
		d.pieno(6, 42, 176, 60, 0xF1D66A);
		for (int k = 0; k <= 32; k++) {
			d.pieno(zero + k * per, 42, zero + k * per + 1, k % 10 == 0 ? 52 : k % 5 == 0 ? 49 : 46, 0x2A2E32);
			if (k % 10 == 0) {
				d.scritta(zero + k * per, 52, Integer.toString(k), 0x2A2E32);
			}
		}
		int end = zero + cm * per, high = Math.clamp(cm * 2 / 3 + 4, 9, 17), mid = 26, tail = end - Math.max(8, cm);
		d.poligono(f.tinta, zero, mid, zero + high / 2, mid - high * 2 / 3, (zero + tail) / 2, mid - high, tail, mid - 3, end, mid - high * 2 / 3, end - 4, mid, end, mid + high * 2 / 3, tail, mid + 3, (zero + tail) / 2, mid + high, zero + high / 2, mid + high * 2 / 3);
		d.pieno(zero + 5, mid - 3, zero + 8, mid, 0x1B1B1B).linea(0xC2392E, zero, 8, zero, 42).linea(0xC2392E, end, 8, end, 42);
		return new Domanda(List.of(t("pesca", t("pesce." + f.id), f.minimo)), d, List.of(t("pesca.si"), t("pesca.no"), t("pesca.gatto")), Quesiti.una(small ? 1 : 0));
	}
}
