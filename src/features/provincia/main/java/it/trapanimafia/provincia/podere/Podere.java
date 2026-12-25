package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Filiera;
import it.trapanimafia.world.gen.CityHash;

/**
 * A farm somebody works (phase 25 [IT-12 to IT-19]): how its plants are, the weeds, the water, what has been pruned; what will be picked, what stands in the crates; the well, the turn of the irrigation. It
 * lives a day at a time, also when nobody is there. Saved as its fields. Pure.
 */
public final class Podere {
	/** How it is held; a neighbour that has bought it is nobody's player. */
	public static final String PROPRIETA = "proprieta", AFFITTO = "affitto", BANDO = "bando", VICINO = "vicino";
	/** How many plants make a pruning, how many people a team. */
	public static final int POTATE = 16, SQUADRA = 3;
	/** How long the office takes for a well, and the rig to drill it. */
	public static final int ISTRUTTORIA = 5, SCAVO = 3;

	public String chi = "", nome = "", id = "", titolo = "";
	/** Since when, until when it is let (never, for who owns it), the last day lived. */
	public long dal, fino = Long.MAX_VALUE, giorno;
	public double salute = 70, erba = 30, acqua = 60;
	public int potate;
	/** What troubles the plants, and since when; empty for nothing. */
	public String malanno = "";
	public long malannoDal;
	/** Kilos: still on the plants, once the season has begun; picked and in the crates; the day of the last picking; how many loads have been delivered in all. */
	public int attesi, cassette, consegne;
	public long colte;
	/** The day a team comes, or none. */
	public long squadra = -1;
	/** The well: asked for on a day, being drilled since a day, done. The turn of the irrigation: whether one is a member, the last day one has opened, how many times out of turn. */
	public long pozzoChiesto = -1, pozzoScavo = -1, aperta = -1;
	public boolean pozzo, consorzio;
	public int abusi;
	/** Whether it has been mown for the summer, as the Comune asks (phase 26 [VF-34]): then no fire of the country goes over it. */
	public boolean pulito;
	/** The cellar beside the vines, the mill beside the olives, or null. */
	public Cantina cantina;
	public Frantoio frantoio;
	/** Whoever asks for money of who does well, and how it goes. */
	public Minaccia minaccia = new Minaccia();
	/** What the cooperative pays at once of a harvest, in hundredths, when who has the farm is a member; worked out each time, not saved. */
	public transient int acconto;
	/** The last day one was told off for the water: once a day. */
	public long ripreso = -1;

	public static Podere nuovo(String who, String name, Particella p, String title, long day) {
		Podere o = new Podere();
		o.chi = who;
		o.nome = name;
		o.id = p.id();
		o.titolo = title;
		o.dal = day;
		o.giorno = day;
		if (title.equals(BANDO)) { // nobody has been there for years
			o.salute = 34;
			o.erba = 100;
			o.acqua = 40;
		}
		o.stagione(day);
		return o;
	}

	public Particella dove() {
		return Particella.di(id);
	}

	Coltura coltura() {
		return dove().coltura();
	}

	private Filiera filiera() {
		return Filiera.di(coltura().filiera);
	}

	private long tiro(long day, int salt) {
		return Math.floorMod(CityHash.mix(id.hashCode() * 31L + salt * 7_919L ^ day * 0x9E3779B97F4A7C15L), 100L);
	}

	/** Whether it does well enough for others to notice. */
	public boolean florido() {
		return salute >= 55 && (consegne >= 2 || cantina != null || frantoio != null);
	}

	/** Lives until a day. */
	public void fino(long day) {
		for (long d = Math.max(giorno + 1, day - 56); d <= day; d++) {
			avanza(d, Tempo.di(d), Tempo.mese(d));
		}
		giorno = Math.max(giorno, day);
	}

	void avanza(long day, Tempo.Giorno weather, int month) {
		sera(day - 1, 24);
		if (cantina != null) {
			cantina.avanza(day);
		}
		boolean green = month >= 10 || month <= 5;
		erba = Math.min(100, erba + (green ? weather.pioggia() > 0 ? 9 : 5 : 1.5));
		double hot = weather.massima() >= 30 ? 1.7 : weather.massima() >= 23 ? 1 : 0.3;
		acqua = Math.clamp(acqua - coltura().sete * hot + weather.pioggia() * 4, 0, 100);
		if (malanno.isEmpty()) {
			String may = switch (coltura()) {
				case VITE -> month >= 4 && month <= 6 && weather.pioggia() >= 4 ? "peronospora" : "";
				case OLIVO -> month >= 8 && month <= 10 && weather.massima() < 31 ? "mosca" : "";
				case AGRUMI -> month >= 5 && month <= 9 ? "cocciniglia" : "";
			};
			if (!may.isEmpty() && tiro(day, 3) < (coltura() == Coltura.VITE ? 45 : 14)) {
				malanno = may;
				malannoDal = day;
			}
		} else if (day - malannoDal > 9) { // it has done what it could
			malanno = "";
		}
		double thirst = acqua <= 0 ? coltura() == Coltura.AGRUMI ? 5 : 2.5 : 0;
		salute = Math.clamp(salute + (thirst > 0 ? -thirst : 1.6) - (erba > 60 ? 2.4 : 0) - (!malanno.isEmpty() && day - malannoDal >= 2 ? 5 : 0), 12, 100);
		stagione(day);
		if (cassette > 0 && day - colte > 3) { // nobody has taken them away
			cassette = cassette * 7 / 10;
		}
		if (pozzoScavo >= 0 && day - pozzoScavo >= SCAVO) {
			pozzo = true;
			pozzoScavo = -1;
		}
	}

	/** The season begins: so many kilos hang from the plants. It ends: what is left is for the birds, and one starts again. */
	private void stagione(long day) {
		boolean now = filiera().raccoglie(day), before = filiera().raccoglie(day - 1);
		if (now && (!before || day == dal)) {
			attesi = resa(day);
		} else if (!now && before) {
			attesi = 0;
			potate = 0;
		}
	}

	/** Whether who takes a farm finds the plants already picked: somebody left it, on a day, in this same season [NC3-313]. */
	static boolean spoglio(Coltura c, long left, long day) {
		Filiera f = Filiera.di(c.filiera);
		for (long d = left; d <= day; d++) {
			if (d < 0 || day - left > 28 || !f.raccoglie(d)) {
				return false;
			}
		}
		return true;
	}

	/** How many kilos it gives this year. */
	int resa(long day) {
		double year = filiera().annata(day), cared = 0.22 + 0.55 * salute / 100 + 0.23 * Math.min(1, potate / (double) POTATE);
		return (int) Math.round(dove().mq() / 10_000.0 * coltura().resa * dove().varieta().resa * year * cared / 10) * 10;
	}

	/** Whether the pruning, that gives a quarter of the harvest, can be done now. */
	public boolean siPota(int month) {
		return coltura().pota(month) && potate < POTATE;
	}

	/** In the afternoon who has been hired for the day has done it. @return the kilos picked, 0 for none, -1 when the season is over and the money goes back */
	public int sera(long day, double hour) {
		if (squadra < 0 || squadra > day || squadra == day && hour < 15) {
			return 0;
		}
		if (!filiera().alLavoro(squadra)) { // rain, or Sunday: the first good day
			for (long d = squadra + 1; d <= squadra + 9; d++) {
				if (filiera().alLavoro(d)) {
					squadra = d;
					return squadra <= day ? sera(day, hour) : 0;
				}
			}
			squadra = -1;
			return -1;
		}
		int got = coglie(SQUADRA * coltura().aPersona, squadra);
		squadra = -1;
		return got;
	}

	/** Picks so many kilos, as many as there are. */
	public int coglie(int kilos, long day) {
		int got = Math.min(kilos, attesi);
		attesi -= got;
		cassette += got;
		if (got > 0) {
			colte = day;
		}
		return got;
	}

	/** How good what is in the crates is: the sugar of the grapes, the yield of the olives. It falls when it waits. */
	public double qualita(long day) {
		double base = coltura() == Coltura.VITE ? 19.4 : 14.4;
		return Math.round((base + salute / 100 * 2.2 + tardi(colte > 0 && cassette > 0 ? colte : day) * dove().varieta().dolce - Math.max(0, day - colte - 1) * 1.1) * 10) / 10.0;
	}

	/** How many days of the season have gone by: what is picked at its end is sweeter, or gives more oil; at its beginning it is fresher. */
	public int tardi(long day) {
		int late = 0;
		for (long d = day; filiera().raccoglie(d - 1) && late < 5; d--) {
			late++;
		}
		return late;
	}

	/** Cuts the weeds. */
	public boolean zappa(double much) {
		if (erba < 4) {
			return false;
		}
		erba = Math.max(0, erba - much);
		return true;
	}

	// ------------------------------------------------------------------ the water

	/** The day of the week the irrigation passes here, and from which hour: four hours at dawn, or before the evening. */
	public int turno() {
		return Math.floorMod(id.hashCode() * 31, 6);
	}

	public double turnoDalle() {
		return (id.hashCode() & 8) == 0 ? 6 : 16;
	}

	/** Opens the sluice: "si" in one's turn, "gia" twice in a day, "richiamo" the first time out of turn, "multa" after that, "aspetta" for the rest of that day. */
	public String apre(long day, int weekday, double hour) {
		if (aperta == day) {
			return "gia";
		}
		if (weekday == turno() && hour >= turnoDalle() && hour < turnoDalle() + 4) {
			aperta = day;
			acqua = 100;
			return "si";
		}
		if (ripreso == day) { // a hand kept on the wheel is one gesture [NC3-307]
			return "aspetta";
		}
		ripreso = day;
		return ++abusi == 1 ? "richiamo" : "multa";
	}

	/** Whether the paper for the well has come. */
	public boolean autorizzato(long day) {
		return pozzoChiesto >= 0 && day - pozzoChiesto >= ISTRUTTORIA;
	}
}
