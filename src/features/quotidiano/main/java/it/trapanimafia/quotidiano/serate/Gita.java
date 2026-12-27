package it.trapanimafia.quotidiano.serate;

import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The school trip (phase 32 [AD-31]): at seven in the morning, before a coach, a teacher counts. There were twenty-two; there are twenty-one; there are twenty-three. One lends one's eyes: twice one counts, and the third time there is one missing and one
 * has to say where. Server thread, but for the pictures.
 */
final class Gita implements Pagine.Libro {
	static final int CONTE = 2;
	static final String FOGLIO = "gita", K = "trapani_mafia.gita.";

	private static final class Appello {
		final Momento m;
		final long seme;
		int giro;
		/** What one has said the last time, or −1; whether it was right. */
		int detto = -1, giuste;

		Appello(Momento m, long seed) {
			this.m = m;
			seme = seed;
		}
	}

	private static final Map<UUID, Appello> APPELLI = new HashMap<>();

	static void clear() {
		APPELLI.clear();
	}

	static void register() {
		Pagine.register(FOGLIO, new Gita());
		Giornate.gioco(FOGLIO, (p, m) -> {
			APPELLI.put(p.getUUID(), new Appello(m, Vita.giorno(p) * 389 + p.getUUID().hashCode()));
			Pagine.mostra(p, FOGLIO + ":");
		});
	}

	/** How many there are to be seen the first and the second time. Pure. */
	static int quanti(long seed, int round) {
		return 13 + (int) Math.floorMod(CityHash.mix(seed + round * 71L), 9L);
	}

	/** Where the missing one is: 0 at the bar, 1 already on the coach, 2 on the wall behind. Pure. */
	static int dove(long seed) {
		return (int) Math.floorMod(CityHash.mix(seed * 13 + 5), 3L);
	}

	/** The coach, the teacher with the sheet, and the class, that never stands still. {@code where} for the third time: where the missing one can be seen; −1 before. Pure. */
	static Disegno gruppo(long seed, int round, int many, int where) {
		Random r = new Random(seed * 31 + round);
		Disegno d = new Disegno(104).pieno(0, 0, Disegno.LARGO, 60, 0xF4D29A).pieno(0, 60, Disegno.LARGO, 104, 0xA7A196);
		d.pieno(26, 12, 150, 62, 0xE07B2C).pieno(32, 18, 144, 36, 0x9CCBE4).pieno(30, 44, 146, 47, 0xF4EFE0);
		for (int k = 1; k < 6; k++) {
			d.pieno(32 + k * 19, 18, 34 + k * 19, 36, 0xE07B2C);
		}
		d.pieno(42, 58, 56, 68, 0x1E2024).pieno(116, 58, 130, 68, 0x1E2024);
		d.pieno(155, 22, 178, 62, 0xD9C6A0).pieno(159, 30, 174, 62, 0x5A4634).pieno(155, 12, 178, 24, 0xC2453A).parola(157, 14, "BAR", 0xFFFFFF); // the bar, as always, is there
		d.pieno(0, 46, 22, 62, 0xB9A789).pieno(0, 43, 24, 46, 0xD9C6A0); // and a low wall
		if (where == 0) {
			testa(d, 166, 44, 0x3E8F52, r);
		} else if (where == 1) {
			d.pieno(110, 25, 117, 32, 0xD9A074).pieno(110, 23, 117, 27, 0xC2302C);
		} else if (where == 2) {
			testa(d, 10, 32, 0x3E8F52, r);
		}
		int[][] at = new int[many][];
		for (int n = 0; n < many; n++) {
			for (int t = 0; t < 60; t++) {
				at[n] = new int[] {14 + r.nextInt(150), 66 + r.nextInt(24)};
				boolean close = false;
				for (int o = 0; o < n; o++) {
					close |= Math.abs(at[o][0] - at[n][0]) < 9 && Math.abs(at[o][1] - at[n][1]) < 7;
				}
				if (!close) {
					break;
				}
			}
		}
		java.util.Arrays.sort(at, java.util.Comparator.comparingInt(a -> a[1]));
		int[] shirts = {0x3A6FB4, 0xE8B23A, 0x3E8F52, 0xC2453A, 0x6B4A8C, 0xF4EFE0};
		for (int[] a : at) {
			testa(d, a[0], a[1], shirts[r.nextInt(shirts.length)], r);
		}
		return d;
	}

	private static void testa(Disegno d, int x, int y, int shirt, Random r) {
		int[] hair = {0x3A2620, 0x2A2A2E, 0x8C5A32, 0xC98A3C};
		d.pieno(x - 3, y + 6, x + 4, y + 14, shirt).pieno(x - 3, y, x + 4, y + 6, 0xD9A074).pieno(x - 3, y - 1, x + 4, y + 2, hair[r.nextInt(hair.length)]).pieno(x + 4, y + 7, x + 6, y + 12, 0x4A4E54);
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		Appello a = APPELLI.get(p.getUUID());
		return a == null ? null : foglio(a.seme, a.giro, a.detto);
	}

	/** Pure. */
	static Pagina foglio(long seed, int round, int said) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo"));
		if (said >= 0) {
			int real = quanti(seed, round - 1);
			if (said == real) {
				w.buono(Component.translatable(K + "giusto", real));
			} else {
				w.male(Component.translatable(K + "sbagliato", said, real));
			}
		}
		if (round < CONTE) {
			return w.testo(Component.translatable(K + "conta." + round)).disegno(gruppo(seed, round, quanti(seed, round), -1)).tasto(Component.translatable(K + "scrivi"), FOGLIO + ":conta/*").pagina(FOGLIO);
		}
		w.testo(Component.translatable(K + "manca")).disegno(gruppo(seed, round, 12, dove(seed)));
		for (int k = 0; k < 3; k++) {
			w.tasto(Component.translatable(K + "dove." + k), FOGLIO + ":dove/" + k);
		}
		return w.pagina(FOGLIO);
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		Appello a = APPELLI.get(p.getUUID());
		if (a == null) {
			return;
		}
		if (action.startsWith("conta/") && a.giro < CONTE) {
			int said;
			try {
				said = Integer.parseInt(action.substring(6).trim());
			} catch (NumberFormatException e) {
				Vita.sotto(p, ChatFormatting.GRAY, "giochi.fenicotteri.un_numero");
				return;
			}
			a.detto = Math.clamp(said, 0, 99);
			a.giuste += a.detto == quanti(a.seme, a.giro) ? 1 : 0;
			a.giro++;
			Pagine.mostra(p, FOGLIO + ":");
		} else if (action.startsWith("dove/") && a.giro >= CONTE) {
			boolean right = Integer.parseInt(action.substring(5)) == dove(a.seme);
			APPELLI.remove(p.getUUID());
			Pagine.chiudi(p);
			Vita.scrive(p, right ? ChatFormatting.GREEN : ChatFormatting.YELLOW, right ? "gita.trovato." + dove(a.seme) : "gita.non_li");
			for (CittadinoEntity e : Giornate.chi((ServerLevel) p.level(), a.m)) {
				Vita.dice(e, right ? "gita.dice.bene" : "gita.dice.male");
				Vita.affetto(p, e.resident(), 1);
				break;
			}
			if (right || a.giuste > 0) {
				Giornate.compiuta(p, a.m.id(), Vita.giorno(p));
			}
		}
	}
}
