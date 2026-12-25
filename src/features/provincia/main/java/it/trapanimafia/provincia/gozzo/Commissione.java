package it.trapanimafia.provincia.gozzo;

import it.trapanimafia.arredi.Gozzo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.vita.Scalo;
import it.trapanimafia.provincia.Tabella;

import java.util.Collection;
import java.util.List;

/**
 * A boat ordered from the shipwright (phase 25 [IT-46]): its paint, its sign, its name, and the days of work of who will row it. He makes one at a time, a boat every sixteen days; every morning one gives a
 * hand it costs a little less and comes out a little better. Saved as its fields; money in cents. Pure.
 */
public final class Commissione {
	/** Which boat of the yard it is ({@link Scalo#turno}); its number, never used twice; how many times it has been made again. */
	public long turno = -1;
	public int numero, copia;
	public String chi = "", nome = "";
	public int colore, segno, mani;
	public long ordinata = -1, mano = -1, varata = -1, pece = -1, pagato;
	/** The last thing the shipwright has rung up about: 0 nothing, 1 the ribs, 2 the planks, 3 the paint, 4 it is ready. */
	public int detto;

	/** What there is to do in a morning, piece by piece, by how far the boat is. */
	private static final List<String> TAVOLA = List.of("catasta_tavole", "banco_ascia", "scafo_"), PECE = List.of("pentola_pece", "scafo_"), VERNICE = List.of("banco_ascia", "scafo_");
	private static final int TAVOLE = 3, GIRI = 4;

	/** The pieces to touch in a morning, in order; none when the stocks are empty. */
	public static List<String> passi(Scalo.Fase phase) {
		List<String> one = switch (phase) {
			case ORDINATE -> TAVOLA;
			case FASCIAME -> PECE;
			case DIPINTO -> VERNICE;
			case VUOTO -> List.of();
		};
		List<String> out = new java.util.ArrayList<>();
		for (int k = 0; k < (phase == Scalo.Fase.ORDINATE ? TAVOLE : GIRI); k++) {
			out.addAll(one);
		}
		return out;
	}

	/** The first boat nobody has asked for yet: the one on the stocks only while there is nothing but the keel. */
	public static long libero(Collection<Commissione> all, long day) {
		long turn = Scalo.turno(day);
		if (day - Scalo.inizio(turn) > 1) {
			turn++;
		}
		for (long t = turn; ; t++) {
			long now = t;
			if (all.stream().noneMatch(c -> c.turno == now)) {
				return t;
			}
		}
	}

	/** What it costs in all, less what one's own hands have done. */
	public long prezzo() {
		return Tabella.cents("gozzo.prezzo") - mani * Tabella.cents("gozzo.mano");
	}

	public long saldo() {
		return Math.max(0, prezzo() - pagato);
	}

	/** Whether it is this one that is on the stocks on a day. */
	public boolean sulloScalo(long day) {
		return varata < 0 && Scalo.turno(day) == turno;
	}

	/** It is finished: it waits for who has ordered it. */
	public boolean pronta(long day) {
		return varata < 0 && day >= Scalo.inizio(turno) + 15;
	}

	/** Whether one may still give a hand today. */
	public boolean aiuta(long day) {
		return sulloScalo(day) && mano != day && mani < Tabella.intero("gozzo.mani") && Scalo.fase(day) != Scalo.Fase.VUOTO;
	}

	/** A morning of work is done. */
	public void fatto(long day) {
		mani++;
		mano = day;
	}

	/** It goes into the water. */
	public void vara(long day) {
		varata = pece = day;
	}

	/** Days before it wants its pitch again; none or less when it takes in water. */
	public long tiene(long day) {
		return pece + Gozzo.PECE - day;
	}

	/** What there is to tell on a day: 1 to 4, or 0. */
	public int novita(long day) {
		if (varata >= 0) {
			return 0;
		}
		long at = day - Scalo.inizio(turno);
		int now = at >= 15 ? 4 : at >= 12 ? 3 : at >= 6 ? 2 : at >= 0 ? 1 : 0;
		if (now <= detto) {
			return 0;
		}
		detto = now;
		return now;
	}

	/** What the boat itself carries: which one it is. */
	public String serie() {
		return numero + "/" + copia;
	}

	/** What stands on the stocks when it is painted: its own colour. */
	public String scafo() {
		String paint = Gozzo.COLORI[Math.floorMod(colore, Gozzo.COLORI.length)];
		return paint.equals("azzurro") ? "scafo_dipinto" : "scafo_" + paint;
	}

	/** The year of the game in which it was launched, from one. */
	public long anno() {
		return Math.floorDiv(varata, (long) CityCalendar.CYCLE) + 1;
	}
}
