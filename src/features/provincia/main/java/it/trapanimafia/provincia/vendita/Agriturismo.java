package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * Rooms to let on a farm of one's own (phase 25 [IT-33]): the farmhouse put right, up to three rooms, the code that has to be shown, the guests who come for a few nights, the breakfast and the supper of
 * Saturday made with what the land gives, what they write in the book when they go. It lives a day at a time. Saved as its fields; money in cents. Pure.
 */
public final class Agriturismo {
	public static final int CAMERE = 3;
	/** The rates one may ask, in hundredths of the usual. */
	public static final int[] TARIFFE = {75, 100, 130};

	/** Who has a room. */
	public static final class Ospiti {
		public String nome = "";
		public int camera, persone;
		public long dal, fino;
		/** How many mornings there was nothing on the table; whether somebody has asked them how it is going. */
		public int digiuni;
		public boolean salutati;
	}

	public String chi = "", id = "", comune = "";
	/** Since when the works go on; the day the code was asked for, or -1; the last day lived. */
	public long lavori, codice = -1, giorno;
	public int camere = 1, tariffa = 100;
	public double pulizia = 100, voto = 3.5;
	public int recensioni;
	/** Portions ready for the breakfasts and for the suppers; how many of them are of one's own. */
	public int colazione, tavola, colazioneMia, tavolaMia;
	public List<Ospiti> ospiti = new ArrayList<>();
	/** The last pages of the book: "stars|name|which words", the newest first. */
	public List<String> libro = new ArrayList<>();
	public long incassoAnno;
	/** The last supper: which day, how many people. */
	public long cenaGiorno = -1;
	public int cenaGente;

	/** What a day has brought: money, and things to tell ("arrivi|n", "voto|stars|name", "cena|people", "digiuno"). */
	public record Giornata(long soldi, List<String> fatti) {
	}

	public static Agriturismo nuovo(String who, String farm, long day) {
		Agriturismo a = new Agriturismo();
		a.chi = who;
		a.id = farm;
		a.comune = farm.substring(0, farm.indexOf('/'));
		a.lavori = day;
		a.giorno = day;
		return a;
	}

	private long tiro(long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(id.hashCode() * 31L + salt * 7_919L ^ day * 0x9E3779B97F4A7C15L), of);
	}

	public boolean finita(long day) {
		return day - lavori >= Tabella.intero("agriturismo.lavori");
	}

	/** Whether the code has come: it hangs by the door, and it is written in the advertisements. */
	public boolean codice(long day) {
		return codice >= 0 && day - codice >= Tabella.intero("agriturismo.codice_giorni");
	}

	public boolean aperto(long day) {
		return finita(day) && codice(day);
	}

	public CasaColonica.Aspetto aspetto(long day) {
		return new CasaColonica.Aspetto(camere, finita(day), codice(day));
	}

	/** What a room costs a night. */
	public long notte(long day) {
		double season = Tabella.interi("agriturismo.mesi")[Tempo.mese(day) - 1] / 100.0;
		return Math.round(Tabella.cents("agriturismo.notte") * (0.8 + 0.6 * season) * tariffa / 10_000.0) * 100;
	}

	/** How many sit at the long table on an evening. */
	public int cenaDi(long day) {
		return cenaGiorno == day ? cenaGente : 0;
	}

	// ------------------------------------------------------------------ the pantry of the guests

	private static final Map<String, Map<String, Integer>> PORZIONI = new HashMap<>();

	/** How many portions a thing makes: for the breakfast ("colazione") or for the supper ("tavola"); 0 when it is not for it. */
	public static int porzioni(String when, String item) {
		return PORZIONI.computeIfAbsent(when, k -> {
			Map<String, Integer> out = new HashMap<>();
			for (String one : Tabella.testo("agriturismo." + k).split(" ")) {
				int cut = one.lastIndexOf(':');
				String name = one.substring(0, cut);
				out.put(name.contains(":") ? name : "trapani_mafia:" + name, Integer.parseInt(one.substring(cut + 1)));
			}
			return out;
		}).getOrDefault(item, 0);
	}

	/** Puts something in it: so many pieces, of which so many of one's own. What is for both goes where there is less. */
	public boolean mette(String item, int n, int own) {
		int morning = porzioni("colazione", item), evening = porzioni("tavola", item);
		if (n <= 0 || morning == 0 && evening == 0) {
			return false;
		}
		if (evening == 0 || morning > 0 && colazione <= tavola) {
			colazione += n * morning;
			colazioneMia += Math.min(n, own) * morning;
		} else {
			tavola += n * evening;
			tavolaMia += Math.min(n, own) * evening;
		}
		return true;
	}

	/** How much of what is in it is of one's own, in hundredths. */
	public int proprio() {
		int all = colazione + tavola;
		return all == 0 ? 100 : (colazioneMia + tavolaMia) * 100 / all;
	}

	/** People eat: what is there, and of one's own in proportion. @return how many have eaten */
	private int mangiano(boolean morning, int people) {
		int have = morning ? colazione : tavola, mine = morning ? colazioneMia : tavolaMia, eat = Math.min(have, people);
		int less = have == 0 ? 0 : (int) Math.round((double) mine * eat / have);
		if (morning) {
			colazione -= eat;
			colazioneMia = Math.min(colazione, mine - less);
		} else {
			tavola -= eat;
			tavolaMia = Math.min(tavola, mine - less);
		}
		return eat;
	}

	// ------------------------------------------------------------------ the days

	/** Lives until a day. @param regola whether there is an enterprise open behind it: without it nobody new comes */
	public Giornata fino(long day, boolean regola) {
		long money = 0;
		List<String> news = new ArrayList<>();
		for (long d = Math.max(giorno + 1, day - CityCalendar.CYCLE); d <= day; d++) {
			money += avanza(d, regola, news);
		}
		giorno = Math.max(giorno, day);
		return new Giornata(money, news);
	}

	private long avanza(long day, boolean regola, List<String> news) {
		if (!finita(day)) {
			return 0;
		}
		if (CityCalendar.cycleDay(day) == 0) {
			incassoAnno = 0;
		}
		for (Ospiti o : List.copyOf(ospiti)) {
			if (day >= o.fino) {
				ospiti.remove(o);
				recensisce(o, day, news);
			}
		}
		if (regola && codice(day)) {
			double season = Tabella.interi("agriturismo.mesi")[Tempo.mese(day) - 1] / 100.0, price = Math.pow(100.0 / tariffa, 1.3), fame = 0.55 + 0.13 * (voto - 1);
			int came = 0;
			for (int room = 0; room < camere; room++) {
				int one = room;
				if (ospiti.stream().noneMatch(o -> o.camera == one) && tiro(day, 20 + room, 1_000) < season * price * fame * 620) {
					Ospiti o = new Ospiti();
					o.camera = room;
					o.persone = 1 + (int) tiro(day, 30 + room, 3);
					o.dal = day;
					o.fino = day + 2 + tiro(day, 40 + room, 4);
					SplittableRandom rng = new SplittableRandom(CityHash.mix(id.hashCode() * 13L + day * 101 + room));
					boolean female = rng.nextBoolean();
					o.nome = NameBank.firstName(female, 30 + rng.nextInt(35), rng);
					ospiti.add(o);
					came += o.persone;
				}
			}
			if (came > 0) {
				news.add("arrivi|" + came);
			}
		}
		long money = 0;
		boolean hungry = false;
		for (Ospiti o : ospiti) {
			money += notte(day);
			pulizia = Math.max(0, pulizia - Tabella.intero("agriturismo.pulizia_giorno"));
			if (o.dal < day && mangiano(true, o.persone) < o.persone) {
				o.digiuni++;
				hungry = true;
			}
		}
		if (hungry) {
			news.add("digiuno");
		}
		if (CityCalendar.weekday(day) == 5 && aperto(day)) { // Saturday: the long table, for the guests and for who comes from the town
			int inside = ospiti.stream().mapToInt(o -> o.persone).sum(), seats = Tabella.intero("agriturismo.posti_cena");
			int outside = (int) Math.min(seats - Math.min(seats, inside), Math.round((2 + tiro(day, 50, 5)) * (0.6 + 0.12 * voto)));
			int want = Math.min(seats, inside + outside);
			if (want > 0 && tavola >= want) {
				mangiano(false, want);
				money += want * Tabella.cents("agriturismo.cena");
				pulizia = Math.max(0, pulizia - 6);
				news.add("cena|" + want);
				cenaGiorno = day;
				cenaGente = want;
			}
		}
		incassoAnno += money;
		return money;
	}

	/** What somebody writes in the book when they go. */
	private void recensisce(Ospiti o, long day, List<String> news) {
		double s = 3.1 + (pulizia >= 75 ? 0.8 : pulizia >= 45 ? 0 : pulizia >= 20 ? -1 : -1.8) + (o.digiuni == 0 ? 0.6 : -0.7 * Math.min(2, o.digiuni)) + (o.salutati ? 0.6 : 0)
				+ (proprio() >= Tabella.intero("agriturismo.proprio") ? 0.3 : -0.4) + (tariffa > 100 ? -0.4 : tariffa < 100 ? 0.3 : 0) + (tiro(day, 60 + o.camera, 100) - 50) / 90.0;
		int stars = Math.clamp((int) Math.round(s), 1, 5);
		int seen = Math.min(recensioni, 9);
		voto = (voto * (seen + 1) + stars) / (seen + 2);
		recensioni++;
		String why = stars >= 4 ? o.salutati ? "bene_accolti" : o.digiuni == 0 ? "bene_tavola" : "bene" : pulizia < 45 ? "male_sporco" : o.digiuni > 0 ? "male_digiuno" : proprio() < Tabella.intero("agriturismo.proprio") ? "male_comprato" : "cosi";
		libro.addFirst(stars + "|" + o.nome + "|" + why + "." + tiro(day, 70 + o.camera, 89) * 3 / 89);
		while (libro.size() > 5) {
			libro.removeLast();
		}
		news.add("voto|" + stars + "|" + o.nome);
	}
}
