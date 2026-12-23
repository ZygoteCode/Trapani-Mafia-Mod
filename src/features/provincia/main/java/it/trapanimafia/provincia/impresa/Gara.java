package it.trapanimafia.provincia.impresa;

import it.trapanimafia.world.gen.CityHash;

/**
 * A tender of a town (phase 25 [IT-50]): every two weeks some work or some supplies, a price to start from, sealed offers, the lowest wins; one that is too low is looked into, and only who is well known can
 * explain it. Saved as its fields. Pure.
 */
public final class Gara {
	public static final int OGNI = 14, BUSTE = 2, SERVONO = 2;
	public static final String[] OGGETTI = {"mensa", "verde", "marciapiede", "arredi"};

	public String oggetto = "";
	/** The price to start from and what one has offered, in cents; the day of the offer; how many days of work are left once it has been won. */
	public long base, offerta, giorno;
	public int restano, mancati;
	public boolean vinta;

	/** The tender that is open in a town on a day; null in the second of the two weeks. */
	public static Gara aperta(String town, long day) {
		long turn = Math.floorDiv(day, (long) OGNI), h = CityHash.mix(town.hashCode() * 61L + turn);
		if (Math.floorMod(day, (long) OGNI) >= OGNI / 2) {
			return null;
		}
		Gara g = new Gara();
		g.oggetto = OGGETTI[(int) Math.floorMod(h, (long) OGGETTI.length)];
		g.base = Math.round(SERVONO * Forma.cents("gara_base_euro_a_persona") * Forma.numero("gara_giorni") * (0.92 + Math.floorMod(h >>> 8, 17L) / 100.0) / 1_000) * 1_000;
		return g;
	}

	/** Puts in an offer so many hundredths under the price. */
	public Gara offre(int off, long day) {
		Gara g = new Gara();
		g.oggetto = oggetto;
		g.base = base;
		g.offerta = base * (100 - Math.clamp(off, 0, 60)) / 100;
		g.giorno = day;
		return g;
	}

	public int ribasso() {
		return (int) (100 - offerta * 100 / base);
	}

	/** What the best of the others takes off, of a hundred: from 4 to 21. */
	int rivale(String town) {
		return 4 + (int) Math.floorMod(CityHash.mix(town.hashCode() * 67L + Math.floorDiv(giorno, (long) OGNI)), 18L);
	}

	/** Opens the envelopes: "vinta", "persa", or "anomala" when it is too low to be believed. */
	public String esito(String town, int fame) {
		if (ribasso() > Forma.numero("gara_ribasso_anomalo") && fame < 65) {
			return "anomala";
		}
		if (ribasso() <= rivale(town)) {
			return "persa";
		}
		vinta = true;
		restano = (int) Forma.numero("gara_giorni");
		return "vinta";
	}

	public long alGiorno() {
		return offerta / (long) Forma.numero("gara_giorni");
	}
}
