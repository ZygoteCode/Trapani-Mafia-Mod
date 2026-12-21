package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Tempo;

import java.util.Map;
import java.util.SplittableRandom;
import java.util.TreeMap;

/**
 * The water of the province (phase 20 [PV-14]): the great reservoir that fills with the rain of the winter, the wells, the desalination plants of Trapani and of the islands,
 * and what of all this reaches the taps of each comune through pipes that lose some on the way. Under a certain pressure a town has its water by turns, three days in seven
 * without; when it is worse still the tanker stands in the square on the dry days. Now and then a main bursts under a street. All the figures are the game's own. Pure.
 */
public final class Acquedotto {
	/** Under how much the turns begin, over how much they end, under how much the tankers come, and under how much there are four dry days in seven. */
	static final double TURNI = 43, FINE = 52, BOTTI = 37, PEGGIO = 23;
	/** From when to when there is water on the good days of a turn. */
	static final double DALLE = 6, ALLE = 14;
	/** The least of the reservoir that can be drawn. */
	private static final double FONDO = 0.08;

	/** A burst main. Mutable, saved as it is. */
	public static final class Guasto {
		public long dal, fino;
		/** Whether somebody has already telephoned. */
		public boolean segnalato;
	}

	/** Mutable, saved as it is. */
	public static final class Dati {
		/** How full the reservoir and the water table are, 0 to 1. */
		public double invaso = 0.6, falda = 0.62;
		/** For how many days the desalination plant of Trapani is still stopped. */
		public int fermo;
		/** By comune: how much reaches the taps, 0 to 100. */
		public Map<String, Double> pressione = new TreeMap<>();
		/** By comune: since when it has its water by turns. */
		public Map<String, Long> turni = new TreeMap<>();
		public Map<String, Guasto> guasti = new TreeMap<>();
	}

	/** Of what the water of a comune is made: of the reservoir, of the plant of Trapani, of the wells, of a plant of its own. In hundredths. */
	record Fonti(int invaso, int dissalatore, int pozzi, int proprio) {
	}

	private Acquedotto() {
	}

	static Fonti fonti(Comuni.Profilo c) {
		if (c.isola()) {
			return new Fonti(0, 0, 0, 100);
		}
		return switch (c.zona()) {
			case "citta", "costa_nord" -> new Fonti(45, 30, 25, 0);
			case "golfo" -> new Fonti(40, 0, 60, 0);
			default -> new Fonti(60, 0, 40, 0);
		};
	}

	/** How much of what is asked a source gives when it is so full. */
	private static double gives(double level) {
		return Math.clamp((level - FONDO) / 0.46, 0, 1);
	}

	/** How much of the rain of a year ends up in the reservoir: some winters the ground drinks it all. */
	static double annata(long day) {
		return 0.45 + new SplittableRandom(Math.floorDiv(day - 20, CityCalendar.CYCLE) * 0xD6E8FEB86659FD93L ^ 0xA2A7AL).nextDouble() * 0.95;
	}

	/** A day more. */
	static void avanza(StatoProvincia s, long day) {
		Dati d = s.acqua;
		SplittableRandom rng = new SplittableRandom(day * 0x9E3779B97F4A7C15L ^ 0xACC0AL);
		Tempo.Giorno w = Tempo.di(day);
		Tempo.Stagione season = Tempo.stagione(day);
		boolean summer = season == Tempo.Stagione.ESTATE;
		double before = d.invaso;
		// good years and bad years: the same rain fills more or less of it; and the fuller it is the more is drawn
		double year = annata(day);
		d.invaso = Math.clamp(d.invaso + w.pioggia() * 0.0036 * year - ((summer ? 0.0135 : season == Tempo.Stagione.INVERNO ? 0.0058 : 0.0084) + (w.massima() >= 30 ? 0.003 : 0)) * (0.55 + 0.9 * d.invaso), 0.03, 1);
		d.falda = Math.clamp(d.falda + w.pioggia() * 0.0021 * year - (summer ? 0.0082 : 0.0046) * (0.55 + 0.9 * d.falda), 0.12, 1);
		if (before >= 0.25 && d.invaso < 0.25) {
			s.fatto(day, "trapani", "acqua_invaso", String.valueOf(Math.round(d.invaso * 100)));
		}
		if (d.fermo > 0) {
			if (--d.fermo == 0) {
				s.fatto(day, "trapani", "acqua_dissalatore_riparte");
			}
		} else if (rng.nextInt(1000) < 16) {
			d.fermo = rng.nextInt(2, 6);
			s.fatto(day, "trapani", "acqua_dissalatore_fermo", String.valueOf(d.fermo));
		}
		for (Comuni.Profilo c : Comuni.all()) {
			SplittableRandom mine = rng.split();
			guasto(s, d, c, day, mine);
			d.pressione.put(c.id(), pressione(s, c, day));
			turni(s, d, c, day);
		}
	}

	/** What reaches the taps of a comune on a day. */
	static double pressione(StatoProvincia s, Comuni.Profilo c, long day) {
		Dati d = s.acqua;
		Fonti f = fonti(c);
		double given = (f.invaso * gives(d.invaso) + f.dissalatore * (d.fermo > 0 ? 0.15 : 1) + f.pozzi * gives(d.falda)) / 100;
		if (f.proprio > 0) {
			// the plant of an island: always the same water, for more people in summer
			given = 0.84;
		}
		boolean summer = Tempo.stagione(day) == Tempo.Stagione.ESTATE;
		double asked = 1 + (summer ? 0.09 * c.problema(Problema.TURISMO) + 0.05 : 0) + (Tempo.di(day).massima() >= 33 ? 0.06 : 0), lost = 0.08 * c.problema(Problema.ACQUA);
		return Math.clamp(100 * (given * (1 - lost) / asked) - (d.guasti.containsKey(c.id()) ? 26 : 0), 2, 100);
	}

	/** Now and then a main bursts, where the pipes are old more often; it lasts a day or more, less when somebody telephones. */
	private static void guasto(StatoProvincia s, Dati d, Comuni.Profilo c, long day, SplittableRandom rng) {
		Guasto g = d.guasti.get(c.id());
		if (g != null) {
			if (day >= g.fino) {
				d.guasti.remove(c.id());
				s.fatto(day, c.id(), "acqua_riparata");
			}
		} else if (rng.nextInt(1000) < 9 + 5 * c.problema(Problema.ACQUA)) {
			g = new Guasto();
			g.dal = day;
			g.fino = day + rng.nextInt(2, 5);
			d.guasti.put(c.id(), g);
			s.fatto(day, c.id(), "acqua_guasto");
		}
	}

	private static void turni(StatoProvincia s, Dati d, Comuni.Profilo c, long day) {
		if (c.id().equals("trapani")) {
			return; // the city has its own turns, quarter by quarter (civic)
		}
		double now = s.paesi.get(c.id()).indice(Problema.ACQUA);
		if (d.turni.containsKey(c.id())) {
			if (now > FINE) {
				s.fatto(day, c.id(), "acqua_fine", String.valueOf(day - d.turni.remove(c.id())));
			}
		} else if (now < TURNI) {
			d.turni.put(c.id(), day);
			s.fatto(day, c.id(), "acqua_turni");
		}
	}

	// ------------------------------------------------------------------ what one asks

	/** Whether a comune has its water by turns. */
	public static boolean aTurni(StatoProvincia s, String comune) {
		return s.acqua.turni.containsKey(comune);
	}

	/** Whether a day of the turns is one of those without water: three in seven, four when it is at its worst. */
	public static boolean secco(StatoProvincia s, String comune, long day) {
		if (!aTurni(s, comune)) {
			return false;
		}
		long k = Math.floorMod(day + comune.hashCode(), 7L);
		return s.paesi.get(comune).indice(Problema.ACQUA) < PEGGIO ? k % 2 == 0 : k % 2 == 1;
	}

	/** Whether the taps of a comune give water at an hour of a day. */
	public static boolean acqua(StatoProvincia s, String comune, long day, double hour) {
		return !aTurni(s, comune) || !secco(s, comune, day) && hour >= DALLE && hour < ALLE;
	}

	/** Whether the tanker stands in the square of a comune on a day: on the dry ones, when the turns alone are not enough. */
	public static boolean autobotte(StatoProvincia s, String comune, long day) {
		return secco(s, comune, day) && s.paesi.get(comune).indice(Problema.ACQUA) < BOTTI && CityCalendar.weekday(day) != 6;
	}

	/** Somebody has telephoned about a burst main: the men come tomorrow. @return false when it was known already */
	public static boolean segnala(StatoProvincia s, String comune, long day) {
		Guasto g = s.acqua.guasti.get(comune);
		if (g == null || g.segnalato) {
			return false;
		}
		g.segnalato = true;
		g.fino = Math.min(g.fino, day + 1);
		return true;
	}
}
