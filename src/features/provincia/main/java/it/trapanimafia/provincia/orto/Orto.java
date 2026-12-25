package it.trapanimafia.provincia.orto;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * A plot of twelve beds (phase 25 [IT-1 to IT-7]): what is sown, how much water each bed has, how it is; the weeds, the insects; the tank that fills with the rain and with what the pipes bring, little in a
 * dry year; the box of the compost. It lives a day at a time, also when nobody is there. Saved as its fields. Pure.
 */
public final class Orto {
	public static final int CELLE = 12, CISTERNA = 140, INNAFFIO = 45, PIENA = 100;
	/** How long a plot is let for, and at what price, in cents. */
	public static final int AFFITTO = 28;
	public static final long CANONE = 1_200;
	/** How many days the scraps take to become earth, how many handfuls the box holds. */
	static final int MATURA = 6, COMPOSTO = 12;

	/** A bed: what grows in it, how far it is in days of growth, its water and its health from 0 to 100, what troubles it; whether it has had good earth. */
	public static final class Cella {
		public String che = "";
		public double acqua, fatto;
		public int salute = 100, matura;
		public boolean erbacce, insetti, terriccio;
		/** Whether the earth has been turned with the spade before sowing; for how many days it is still as the rake has left it. */
		public boolean vangata;
		public int rastrellata;

		public boolean libera() {
			return che.isEmpty();
		}

		/** From 1, just up, to 4, ripe; 0 for nothing. */
		public int stadio() {
			Ortaggio o = Ortaggio.di(che);
			return o == null ? 0 : fatto >= o.giorni() ? 4 : 1 + Math.min(2, (int) (fatto / o.giorni() * 3));
		}

		/** From one to three stars. */
		public int qualita() {
			return salute >= 85 ? 3 : salute >= 55 ? 2 : 1;
		}

		/** What is picked: more where it has been looked after, and where the earth is good. */
		public int resa() {
			Ortaggio o = Ortaggio.di(che);
			return o == null ? 0 : Math.max(1, (int) Math.round(o.resa() * (0.35 + salute / 154.0)) + (terriccio ? 1 : 0));
		}
	}

	public String chi = "", nome = "", comune = "";
	/** Whether a shed for the tools stands in it. */
	public boolean capanno;
	public int lotto;
	/** Until which day it is let; the last day lived; what one is about to sow. */
	public long fino, giorno;
	public String scelta = "";
	public List<Cella> celle = new ArrayList<>();
	public int cisterna = 60, terriccio;
	/** What dries in the sun on the board: strattu, secchi, or nothing; how much of it, and how many days of sun it has had. */
	public String tavola = "";
	public int tavolaQuanti, sole;
	/** The families that come for a box on Saturdays; the last Saturday they got it; what a trattoria has asked for. */
	public int abbonati;
	public long cassetta = Long.MIN_VALUE;
	public Ordine ordine;
	/** The turn of two days of the last order that is over, delivered or not: the same trattoria does not call twice for it [NC3-305]. */
	public long chiuso = -1;
	/** What is in the box, in handfuls, and since when. */
	public int scarti;
	public long dal;

	public static Orto nuovo(String who, String name, String town, int plot, long day) {
		Orto o = new Orto();
		o.chi = who;
		o.nome = name;
		o.comune = town;
		o.lotto = plot;
		o.fino = day + AFFITTO;
		o.giorno = day;
		for (int k = 0; k < CELLE; k++) {
			o.celle.add(new Cella());
		}
		return o;
	}

	private long tiro(long day, int cell, int salt) {
		return Math.floorMod(CityHash.mix(comune.hashCode() * 31L + lotto * 7L + cell * 131L + salt * 7_919L ^ day * 0x9E3779B97F4A7C15L), 100L);
	}

	/** Lives until a day. @param pressure how much water there is in the pipes of the town, from 0 to 100 */
	public void fino(long day, double pressure) {
		for (long d = Math.max(giorno + 1, day - 28); d <= day; d++) {
			avanza(d, Tempo.di(d), Tempo.mese(d), pressure);
		}
		giorno = Math.max(giorno, day);
	}

	void avanza(long day, Tempo.Giorno weather, int month, double pressure) {
		cisterna = Math.min(CISTERNA, cisterna + weather.pioggia() * 2 + (int) (pressure * 0.55));
		for (int k = 0; k < celle.size(); k++) {
			Cella c = celle.get(k);
			c.acqua = Math.min(PIENA, c.acqua + weather.pioggia() * 4);
			if (tiro(day, k, 1) < (c.libera() ? 9 : 12) / (c.rastrellata > 0 ? 3 : 1)) {
				c.erbacce = true;
			}
			c.rastrellata = Math.max(0, c.rastrellata - 1);
			Ortaggio o = Ortaggio.di(c.che);
			if (o == null) {
				c.acqua = Math.max(0, c.acqua - 15);
				continue;
			}
			c.acqua -= o.acqua() * (weather.massima() >= 28 ? 1.35 : 1) * (c.erbacce ? 1.3 : 1) * (c.vangata ? 0.9 : 1);
			boolean dry = c.acqua < 0;
			c.acqua = Math.max(0, c.acqua);
			if (month >= 3 && month <= 10 && tiro(day, k, 2) < 9) {
				c.insetti = true;
			}
			c.salute = Math.clamp(c.salute + (dry ? -24 : 5) - (c.insetti ? 12 : 0) - (c.erbacce ? 4 : 0), 0, 100);
			if (c.stadio() == 4) {
				if (++c.matura > 5) { // nobody picks it
					c.salute -= 18;
				}
			} else if (!dry && o.cresce().contains(month)) {
				c.fatto += (c.terriccio ? 1.2 : 1) * (c.vangata ? 1.1 : 1);
			}
			if (c.salute <= 0) {
				celle.set(k, new Cella());
				celle.get(k).erbacce = true;
			}
		}
		if (!tavola.isEmpty()) { // the sun does it, the rain undoes it
			sole = weather.pioggia() == 0 ? sole + 1 : weather.pioggia() >= 10 ? Math.max(0, sole - 1) : sole;
		}
		if (abbonati > 0 && it.trapanimafia.core.CityCalendar.weekday(day) == 6 && cassetta < day - 1) { // Saturday has gone by with no box
			abbonati = Math.max(0, abbonati - 2);
		}
		if (scarti > 0 && day - dal >= MATURA) {
			terriccio += scarti / 2;
			scarti = 0;
		}
	}

	// ------------------------------------------------------------------ what one does

	/** Sows a bed. @return whether it could be: it has to be free and clean, and it has to be the season */
	public boolean semina(int cell, Ortaggio what, int month) {
		Cella c = celle.get(cell);
		if (!c.libera() || c.erbacce || what == null || !what.semina().contains(month)) {
			return false;
		}
		Cella n = new Cella();
		n.che = what.id();
		n.acqua = Math.max(c.acqua, 20);
		n.terriccio = c.terriccio;
		n.vangata = c.vangata;
		n.rastrellata = c.rastrellata;
		celle.set(cell, n);
		return true;
	}

	/** How many beds there are in a row. */
	static final int FILA = 4;

	/** A bed and those beside it in its row, as many as one gesture reaches, the nearest first. */
	List<Integer> accanto(int cell, int reach) {
		int row = cell / FILA;
		List<Integer> out = new ArrayList<>();
		for (int k = row * FILA; k < Math.min(celle.size(), (row + 1) * FILA); k++) {
			out.add(k);
		}
		out.sort(java.util.Comparator.comparingInt(k -> Math.abs(k - cell) * 2 + (k < cell ? 1 : 0)));
		return out.subList(0, Math.min(reach, out.size()));
	}

	/** The hoe: the weeds of a bed and of those beside it. @return the beds that have been cleaned */
	public List<Integer> zappa(int cell, int reach) {
		List<Integer> done = new ArrayList<>();
		for (int k : accanto(cell, reach)) {
			if (celle.get(k).erbacce) {
				celle.get(k).erbacce = false;
				done.add(k);
			}
		}
		return done;
	}

	/** The spade: it turns the earth of the beds that are free and clean; what is sown there comes up sooner and drinks less. @return how many */
	public int vanga(int cell, int reach) {
		int done = 0;
		for (int k : accanto(cell, reach)) {
			Cella c = celle.get(k);
			if (c.libera() && !c.erbacce && !c.vangata) {
				c.vangata = true;
				done++;
			}
		}
		return done;
	}

	/** The rake: for some days few weeds come up. */
	public boolean rastrella(int cell, int days) {
		Cella c = celle.get(cell);
		if (c.erbacce || c.rastrellata >= days) {
			return false;
		}
		c.rastrellata = days;
		return true;
	}

	/** The beds one can pick with one gesture: ripe, and of the same thing. */
	public List<Integer> insieme(int cell, int reach) {
		String what = celle.get(cell).che;
		return accanto(cell, reach).stream().filter(k -> celle.get(k).stadio() == 4 && celle.get(k).che.equals(what)).toList();
	}

	/** Waters a bed from the can. */
	public boolean innaffia(int cell) {
		Cella c = celle.get(cell);
		if (c.libera() || c.acqua >= PIENA - 5) {
			return false;
		}
		c.acqua = Math.min(PIENA, c.acqua + INNAFFIO);
		return true;
	}

	/** Pulls up the weeds, picks off the insects: by hand, one thing at a time. @return what has been done, or null */
	public String cura(int cell) {
		Cella c = celle.get(cell);
		if (c.erbacce) {
			c.erbacce = false;
			return "erbacce";
		}
		if (c.insetti) {
			c.insetti = false;
			return "insetti";
		}
		return null;
	}

	/** Puts good earth in a bed. */
	public boolean concima(int cell) {
		Cella c = celle.get(cell);
		if (c.terriccio || terriccio <= 0) {
			return false;
		}
		terriccio--;
		c.terriccio = true;
		return true;
	}

	/** Picks what is ripe: the bed is free again. @return what was there, to know how much and how good; null when it is not ripe */
	public Cella raccoglie(int cell) {
		Cella c = celle.get(cell);
		if (c.stadio() != 4) {
			return null;
		}
		celle.set(cell, new Cella());
		celle.get(cell).acqua = c.acqua;
		return c;
	}

	/** Throws some scraps in the box. */
	public boolean butta(int much, long day) {
		if (scarti >= COMPOSTO) {
			return false;
		}
		dal = scarti == 0 ? day : dal;
		scarti = Math.min(COMPOSTO, scarti + much);
		return true;
	}

	/** How many days of sun it takes; whether what is on the board is ready. */
	public static final int SOLE = 3;

	public boolean pronta() {
		return !tavola.isEmpty() && sole >= SOLE;
	}

	public String pezzoTavola() {
		return tavola.equals("secchi") ? "graticcio_pomodori" : tavola.equals("strattu") ? pronta() ? "scannaturu_scuro" : "scannaturu_fresco" : "";
	}

	/** What a box holds, how many kinds of things at least, and what a family pays for it. */
	public static final int IN_CASSETTA = 4, GENERI = 3, FAMIGLIE = 8;
	public static final long CASSETTA = 700;

	/** The piece a bed looks like. */
	public static String pezzo(Cella c) {
		return c.libera() ? c.erbacce ? "orto_erbacce" : "orto_terra" : "orto_" + c.che + "_" + c.stadio();
	}

	/** A plot nobody has taken yet: the weeds have. */
	public static List<Cella> incolto(String town, int plot) {
		List<Cella> out = new ArrayList<>();
		for (int k = 0; k < CELLE; k++) {
			Cella c = new Cella();
			c.erbacce = Math.floorMod(CityHash.mix(town.hashCode() + plot * 13L + k), 3L) != 0;
			out.add(c);
		}
		return out;
	}

	/** The plot of a pensioner of the town, as it would be on a day: something of the season in every bed, nobody's to pick. */
	public static List<Cella> vicino(String town, int plot, long day) {
		List<Cella> out = new ArrayList<>();
		int month = Tempo.mese(day);
		List<Ortaggio> now = Ortaggio.tutti().stream().filter(o -> o.cresce().contains(month)).toList();
		for (int k = 0; k < CELLE; k++) {
			Cella c = new Cella();
			long h = CityHash.mix(town.hashCode() * 17L + plot * 5L + k / 4 * 3L);
			if (!now.isEmpty() && Math.floorMod(h + k, 9L) != 0) {
				Ortaggio o = now.get((int) Math.floorMod(h >>> 5, (long) now.size()));
				c.che = o.id();
				c.fatto = Math.floorMod(day + h % 7 + k / 4, o.giorni() + 3L);
			}
			out.add(c);
		}
		return out;
	}
}
