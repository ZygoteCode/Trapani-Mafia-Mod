package it.trapanimafia.provincia.politica;

import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Who looks on for a list at the polling station (phase 24 [PE-18]): three things that happen on such a day, each with what the president of the section should be told. One is there to see that the
 * vote is free and secret for everybody, one's own list included. Pure.
 *
 * @param casi   which of the things, in order; {@code giuste} how many have been seen rightly; {@code ultima} what was answered last, -1 for nothing yet
 */
public record Vigilanza(List<Integer> casi, int fatti, int giuste, int ultima) {
	private static final String K = "trapani_mafia.vigilanza.";
	/** The right answer for each of the things that may happen. */
	static final int[] GIUSTE = {1, 0, 2, 1, 0, 2, 0, 1};
	public static final int QUANTI = 3, RISPOSTE = 3;

	public static Vigilanza nuova(long seed) {
		List<Integer> out = new ArrayList<>();
		for (int k = 0; out.size() < QUANTI; k++) {
			int one = (int) Math.floorMod(CityHash.mix(seed + k * 101L), (long) GIUSTE.length);
			if (!out.contains(one)) {
				out.add(one);
			}
		}
		return new Vigilanza(List.copyOf(out), 0, 0, -1);
	}

	public boolean finita() {
		return fatti >= casi.size();
	}

	public Vigilanza risponde(String action) {
		if (finita() || action.length() != 1 || action.charAt(0) < '0' || action.charAt(0) >= '0' + RISPOSTE) {
			return this;
		}
		int k = action.charAt(0) - '0';
		return new Vigilanza(casi, fatti + 1, giuste + (k == GIUSTE[casi.get(fatti)] ? 1 : 0), k);
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	public Pagina pagina() {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo"));
		if (ultima >= 0) {
			int was = casi.get(fatti - 1);
			if (GIUSTE[was] == ultima) {
				w.buono(t("esito." + was));
			} else {
				w.avviso(t("esito." + was));
			}
			w.riga();
		}
		if (finita()) {
			w.testo(t("fine", giuste, casi.size()));
			w.tasto(t("firma"), "vigilanza:fine");
			return w.pagina("vigilanza");
		}
		int now = casi.get(fatti);
		w.piccolo(t("ora." + fatti));
		w.testo(t("caso." + now));
		for (int k = 0; k < RISPOSTE; k++) {
			w.tasto(t("caso." + now + "." + k), "vigilanza:" + k);
		}
		return w.pagina("vigilanza");
	}
}
