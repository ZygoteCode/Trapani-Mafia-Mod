package it.trapanimafia.quotidiano.tempo;

import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

/** A morning in the place of who looks after somebody (phase 32 [AD-6]): breakfast, the little box with the sun and the moon, a story one has already heard, the street. At each step three ways of doing it; the right one is the one that asks. Pure. */
final class Mattinata {
	static final int PASSI = 5, STORIE = 3;
	private static final String T = "trapani_mafia.mattinata.";
	private final long seme;
	private int passo, giuste;
	private int detto = -1;

	Mattinata(long seme) {
		this.seme = seme;
	}

	/** In which order the three ways are written: the right one is number nought. */
	private int[] ordine() {
		return new int[][] {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}}[(int) Math.floorMod(CityHash.mix(seme + passo * 7_919L), 6L)];
	}

	void sceglie(int button) {
		if (finita()) {
			return;
		}
		int what = ordine()[button];
		detto = passo * 3 + what;
		giuste += what == 0 ? 1 : 0;
		passo++;
	}

	int giuste() {
		return giuste;
	}

	int passo() {
		return passo;
	}

	boolean finita() {
		return passo >= PASSI;
	}

	Pagina pagina(String name) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(T + "titolo", name));
		if (detto >= 0) {
			w.piccolo(Component.translatable(T + detto / 3 + ".esito." + detto % 3, name));
		}
		if (finita()) {
			return w.pagina(Assistenti.KIND);
		}
		int story = (int) Math.floorMod(CityHash.mix(seme), (long) STORIE);
		w.testo(Component.translatable(T + passo + (passo == 3 ? "." + story : ""), name));
		int[] order = ordine();
		for (int k = 0; k < 3; k++) {
			w.tasto(Component.translatable(T + passo + ".scelta." + order[k], name), Assistenti.KIND + ":" + k);
		}
		return w.pagina(Assistenti.KIND);
	}
}
