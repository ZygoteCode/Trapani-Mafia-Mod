package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.provincia.Tempo;

import java.util.ArrayList;
import java.util.List;

/** A small orchard somebody has planted (phase 25 [IT-16]): twelve places for a tree, some of them empty, and the water there is in the ground. It lives a day at a time, also when nobody is there. Saved as its fields. Pure. */
public final class Frutteto {
	/** Three rows of four, so many blocks from one another. */
	public static final int POSTI = 12, PER_FILA = 4, PASSO = 6, LARGO = PER_FILA * PASSO, LUNGO = POSTI / PER_FILA * PASSO;

	public String chi = "", nome = "", id = "";
	public long dal, giorno;
	public double acqua = 70;
	/** What one is about to plant: a species, with a plus when it is two years old already. */
	public String scelta = "";
	/** One for each place; null for none. */
	public List<Albero> piante = new ArrayList<>();

	public static Frutteto nuovo(String who, String name, Appezzamento where, long day) {
		Frutteto f = new Frutteto();
		f.chi = who;
		f.nome = name;
		f.id = where.id();
		f.dal = f.giorno = day;
		for (int k = 0; k < POSTI; k++) {
			f.piante.add(null);
		}
		return f;
	}

	public Appezzamento dove() {
		return Appezzamento.di(id);
	}

	/** Lives until a day; who has been away for years finds them as they would be after two. */
	public void fino(long day) {
		for (long d = Math.max(giorno + 1, day - 56); d <= day; d++) {
			avanza(d, Tempo.di(d));
		}
		giorno = Math.max(giorno, day);
	}

	void avanza(long day, Tempo.Giorno weather) {
		int trees = (int) piante.stream().filter(java.util.Objects::nonNull).count();
		double drink = piante.stream().filter(java.util.Objects::nonNull).mapToInt(a -> a.specie().sete).sum() / 12.0;
		acqua = Math.clamp(acqua - 1.2 - drink * (weather.massima() >= 30 ? 1.6 : weather.massima() >= 23 ? 1 : 0.35) + weather.pioggia() * 4, 0, 100);
		if (trees > 0) {
			piante.stream().filter(java.util.Objects::nonNull).forEach(a -> a.avanza(day, acqua));
		}
	}

	public boolean pianta(int place, Specie what, long day, boolean grown) {
		if (place < 0 || place >= POSTI || piante.get(place) != null) {
			return false;
		}
		Albero a = Albero.nuovo(what, day, grown);
		a.avanza(day, acqua);
		piante.set(place, a);
		return true;
	}

	public int alberi() {
		return (int) piante.stream().filter(java.util.Objects::nonNull).count();
	}

	/** Where a place is, from the corner of the piece of land. */
	public static int[] posto(int k) {
		return new int[] {PASSO / 2 + k % PER_FILA * PASSO, PASSO / 2 + k / PER_FILA * PASSO};
	}
}
