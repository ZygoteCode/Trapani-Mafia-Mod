package it.trapanimafia.quotidiano.giochi;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The count of the flamingos (phase 32 [AD-22]): three ponds through the binoculars, one after the other, and a number for each. In winter they are many, in the summer few. What two pairs of eyes have counted goes into the register of the
 * reserve; one bird more or less is forgiven.
 */
final class Fenicotteri implements Pagine.Libro {
	static final int VASCHE = 3;

	private static final class Conto {
		final Momento m;
		final long seme;
		final int[] veri = new int[VASCHE], detti = {-1, -1, -1};
		int vasca;

		Conto(Momento m, long seed, int month) {
			this.m = m;
			seme = seed;
			for (int k = 0; k < VASCHE; k++) {
				veri[k] = quanti(seed, k, month);
			}
		}
	}

	private static final Map<UUID, Conto> CONTI = new HashMap<>();

	/** How many there are in a pond in a month: from a handful in June to a crowd in January. Pure. */
	static int quanti(long seed, int pond, int month) {
		double winter = 0.5 + 0.5 * Math.cos(Math.PI * 2 * (month - 1) / 12.0);
		return (int) Math.round(5 + 23 * winter + Math.floorMod(CityHash.mix(seed + pond * 131L), 9L) - 2);
	}

	/** How far off one may be on a pond. Pure. */
	static boolean giusto(int real, int said) {
		return Math.abs(real - said) <= 1;
	}

	static void comincia(ServerPlayer p, Momento m) {
		CONTI.put(p.getUUID(), new Conto(m, Vita.giorno(p) * 977 + m.id().hashCode(), Tempo.mese(Vita.giorno(p))));
		Pagine.mostra(p, "fenicotteri");
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		Conto c = CONTI.get(p.getUUID());
		String k = "trapani_mafia.giochi.fenicotteri.";
		if (c == null) {
			return Pagina.VUOTA;
		}
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(c.m.chiave("nome")));
		if (c.vasca < VASCHE) {
			w.testo(Component.translatable(k + "guarda", c.vasca + 1, VASCHE)).disegno(vasca(c.seme, c.vasca, c.veri[c.vasca])).tasto(Component.translatable(k + "scrivi"), "conta/*");
			return w.pagina("fenicotteri");
		}
		int all = 0, real = 0;
		for (int v = 0; v < VASCHE; v++) {
			Component line = Component.translatable(k + "riga", v + 1, c.detti[v], c.veri[v]);
			if (giusto(c.veri[v], c.detti[v])) {
				w.buono(line);
			} else {
				w.male(line);
			}
			all += c.detti[v];
			real += c.veri[v];
		}
		return w.riga().testo(Component.translatable(k + "totale", all, real)).pagina("fenicotteri");
	}

	/** The pond as one sees it through the glasses: the water, the banks of salt, the birds one before the other. */
	static Disegno vasca(long seed, int pond, int many) {
		Random r = new Random(seed * 31 + pond);
		Disegno d = new Disegno(96);
		d.pieno(0, 0, Disegno.LARGO, 34, 0xBFDDE8).pieno(0, 34, Disegno.LARGO, 34 + 62, 0x7FB2C4);
		for (int x = 4; x < Disegno.LARGO; x += 30) { // the heaps of salt behind
			d.poligono(0xF4F1EA, x, 34, x + 9, 24, x + 18, 34);
		}
		d.pieno(0, 88, Disegno.LARGO, 88 + 8, 0xB89A72);
		int[][] at = new int[many][];
		for (int n = 0; n < many; n++) {
			at[n] = new int[] {8 + r.nextInt(Disegno.LARGO - 18), 42 + r.nextInt(38)};
			for (int t = 0; t < 40; t++) { // near one another, but each to be seen
				boolean close = false;
				for (int o = 0; o < n; o++) {
					close |= Math.abs(at[o][0] - at[n][0]) < 7 && Math.abs(at[o][1] - at[n][1]) < 5;
				}
				if (!close) {
					break;
				}
				at[n] = new int[] {8 + r.nextInt(Disegno.LARGO - 18), 42 + r.nextInt(38)};
			}
		}
		java.util.Arrays.sort(at, java.util.Comparator.comparingInt(a -> a[1]));
		for (int[] b : at) {
			boolean left = r.nextBoolean(), asleep = r.nextInt(4) == 0;
			int x = b[0], y = b[1], side = left ? -1 : 1;
			d.linea(0xD06A6A, x, y + 2, x, y + 7).pieno(x - 2, y - 1, x - 2 + 5, y - 1 + 3, 0xF2A9AE);
			if (asleep) {
				d.pieno(x - side, y - 3, x - side + 2, y - 3 + 2, 0xF6C4C6);
			} else {
				d.linea(0xF2A9AE, x + side * 2, y - 1, x + side * 3, y - 6).pieno(x + side * 3, y - 7, x + side * 3 + 2, y - 7 + 2, 0xF6C4C6).pieno(x + side * 4, y - 6, x + side * 4 + 1, y - 6 + 1, 0x2A2A2E);
			}
		}
		return d;
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		Conto c = CONTI.get(p.getUUID());
		if (c == null || !action.startsWith("conta/") || c.vasca >= VASCHE) {
			return;
		}
		int said;
		try {
			said = Integer.parseInt(action.substring(6).trim());
		} catch (NumberFormatException e) {
			Vita.sotto(p, ChatFormatting.GRAY, "giochi.fenicotteri.un_numero");
			return;
		}
		c.detti[c.vasca++] = Math.clamp(said, 0, 999);
		Pagine.mostra(p, "fenicotteri");
		if (c.vasca >= VASCHE) {
			int good = 0;
			for (int v = 0; v < VASCHE; v++) {
				good += giusto(c.veri[v], c.detti[v]) ? 1 : 0;
			}
			Vita.scrive(p, good >= 2 ? ChatFormatting.GREEN : ChatFormatting.YELLOW, good >= 2 ? "giochi.fenicotteri.bravo" : "giochi.fenicotteri.ricontiamo", good, VASCHE);
			if (good >= 2) {
				Giornate.compiuta(p, c.m.id(), Vita.giorno(p));
				it.trapanimafia.quotidiano.voci.Gazzettino.fatto(p.level().getServer(), it.trapanimafia.phone.NewsDesk.Foglio.CRONACA, "fenicotteri", "fenicotteri", "=" + java.util.Arrays.stream(c.detti).sum());
			}
		}
	}

	static void clear() {
		CONTI.clear();
	}
}
