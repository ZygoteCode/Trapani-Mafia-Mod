package it.trapanimafia.forze;

import it.trapanimafia.forze.Quesiti.Domanda;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.residents.gen.NameBank;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.TreeSet;

/**
 * The sheets of the civil service and of the volunteers of the Protezione civile (phase 28 [FA-27…FA-30, FA-36]): the talk with who runs a project, the four lessons, the forms of the town hall, the books to put back in their place, the
 * tourists who ask the way, the homework, where one has to find the hint and not the answer, the dates on the food, what an old person has just told; the letters of the radio, the pump, who is missing at the meeting point, what
 * goes up from a wood. Pure.
 */
final class QuesitiCivili {
	/** What the answers of the talk are worth. */
	static final int[][] MOTIVI = {{1, 2, 0}, {2, 1, 0}, {0, 2, 1}, {2, 0, 1}, {1, 0, 2}, {0, 1, 2}};
	/** Which answer is the right one, from 1 to 3, of each written series. */
	static final int[] COSTITUZIONE = {2, 1, 3, 2, 3, 1}, DOVERI = {1, 3, 2, 1, 2, 3}, ALLERTE = {3, 1, 2, 3, 2, 1}, PROGETTO = {2, 3, 1, 2, 1, 3}, MODULI = {1, 3, 2, 1, 3, 2, 1, 2, 3, 1}, COMPITI = {2, 1, 3, 2, 3, 1, 2, 1, 3, 2}, POMPA = {2, 3, 1, 2, 1, 3};
	/** Of each story its three questions. */
	static final int[][] RACCONTI = {{2, 1, 3}, {3, 2, 1}, {1, 3, 2}, {2, 3, 1}};
	/** How many sentences a story has. */
	static final int FRASI = 4;
	/** The letters on the radio, by the towns everybody knows. */
	static final String CITTA = "Ancona Bologna Como Domodossola Empoli Firenze Genova Imola Livorno Milano Napoli Otranto Palermo Roma Savona Torino Udine Venezia";
	static final List<String> PAROLE = List.of("DIGA", "VELA", "FARO", "SALE", "PALA", "TORRE", "PONTE", "FUMO", "VIGNA", "CAMPO", "RIVA", "MOLO", "GRANO", "PIOVE", "STRADA", "MURO", "RAMO", "TUBO", "SERRA", "BOSCO");

	private QuesitiCivili() {
	}

	private static Component t(String key, Object... args) {
		return Quesiti.t(key, args);
	}

	static Domanda di(Serie s, long seed, int n, SplittableRandom rng) {
		return switch (s) {
			case MOTIVI -> {
				int q = Quesiti.pesca(MOTIVI.length, seed, n);
				yield Quesiti.scritta("motivi", q, MOTIVI[q]);
			}
			case COSTITUZIONE -> scelta("costituzione", COSTITUZIONE, seed, n);
			case DOVERI -> scelta("doveri", DOVERI, seed, n);
			case ALLERTE -> scelta("allerte", ALLERTE, seed, n);
			case PROGETTO -> scelta("progetto", PROGETTO, seed, n);
			case MODULI -> scelta("moduli", MODULI, seed, n);
			case COMPITI -> scelta("compiti", COMPITI, seed, n);
			case POMPA -> scelta("pompa", POMPA, seed, n);
			case RACCONTO -> {
				int story = (int) Math.floorMod(seed, (long) RACCONTI.length);
				yield Quesiti.scritta("racconto." + story, n, Quesiti.una(RACCONTI[story][n] - 1));
			}
			case SCHEDE -> scheda(rng);
			case TURISTI -> strada(seed, n);
			case SCADENZE -> n % 2 == 0 ? prima(rng) : siDa(rng);
			case RADIO -> radio(PAROLE.get(Quesiti.pesca(PAROLE.size(), seed, n)), rng);
			case APPELLO -> appello(rng);
			case VEDETTA -> vedetta(seed, n, rng);
			default -> throw new IllegalArgumentException(s.name());
		};
	}

	private static Domanda scelta(String name, int[] right, long seed, int n) {
		int q = Quesiti.pesca(right.length, seed, n);
		return Quesiti.scritta(name, q, Quesiti.una(right[q] - 1));
	}

	/** Three answers of which the first given is the right one, turned round. */
	private static Domanda giro(List<Component> text, Disegno d, List<Component> three, int turn) {
		List<Component> answers = new ArrayList<>();
		int[] worth = new int[three.size()];
		for (int k = 0; k < three.size(); k++) {
			int from = (k + turn) % three.size();
			answers.add(three.get(from));
			worth[k] = from == 0 ? 2 : 0;
		}
		return new Domanda(text, d, answers, worth);
	}

	// ------------------------------------------------------------------ the library

	/** Four books on their shelf by the name of who has written them, and one that has to go back among them. */
	private static Domanda scheda(SplittableRandom rng) {
		TreeSet<String> names = new TreeSet<>();
		while (names.size() < 5) {
			String name = NameBank.surname(rng);
			if (name.length() >= 4 && name.length() <= 10 && !name.contains(" ") && names.stream().noneMatch(o -> o.substring(0, 3).equals(name.substring(0, 3)))) {
				names.add(name);
			}
		}
		List<String> all = new ArrayList<>(names);
		int gap = rng.nextInt(5);
		String back = all.remove(gap);
		int[] spines = {0x7C2E3E, 0x2F5F8A, 0x3E7D45, 0xB8862F};
		Disegno d = new Disegno(64);
		for (int k = 0; k < 4; k++) {
			int x = 14 + 40 * k, high = 8 + 5 * ((k * 7 + gap) % 3);
			d.pieno(x, high, x + 32, 58, spines[k]).pieno(x + 2, high + 4, x + 30, high + 6, 0xE8D9A6).pieno(x + 2, 51, x + 30, 53, 0xE8D9A6).scritta(x + 16, 28, all.get(k).substring(0, 3).toUpperCase(java.util.Locale.ROOT), 0xF6F1E2);
		}
		d.pieno(6, 58, 174, 62, 0x8A6A46);
		List<Integer> gaps = new ArrayList<>(List.of(gap));
		while (gaps.size() < 3) {
			int other = rng.nextInt(5);
			if (!gaps.contains(other)) {
				gaps.add(other);
			}
		}
		return giro(List.of(t("schede", back)), d, gaps.stream().map(g -> g == 0 ? t("schede.prima", all.getFirst()) : g == 4 ? t("schede.dopo", all.getLast()) : t("schede.fra", all.get(g - 1), all.get(g))).toList(), rng.nextInt(3));
	}

	// ------------------------------------------------------------------ the tourists

	/** Which way one goes from the desk of the museum: eight ways of the wind, 0 the north, on clockwise. */
	static int verso(double dx, double dz) {
		return (int) Math.floorMod(Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8L);
	}

	private static Domanda strada(long seed, int n) {
		Enti.Ente from = Enti.di(Incarico.TURISTI);
		Enti.Meta to = Enti.mete().get(Quesiti.pesca(Enti.mete().size(), seed, n));
		double dx = to.x() - from.x(), dz = to.z() - from.z();
		int way = verso(dx, dz), minutes = Math.max(1, (int) Math.round(Math.hypot(dx, dz) / 75));
		List<Component> three = new ArrayList<>();
		for (int off : (seed >> n & 1) == 0 ? new int[] {0, 3, 5} : new int[] {0, 4, 6}) {
			int long_ = off == 0 ? minutes : off % 2 == 0 ? minutes + 3 : Math.max(1, minutes - 1);
			three.add(long_ == 1 ? t("turisti.un_minuto", t("verso." + (way + off) % 8)) : t("turisti.di_la", t("verso." + (way + off) % 8), long_));
		}
		return giro(List.of(t("turisti." + (int) Math.floorMod(seed + n, 3L), t("meta." + to.id()))), null, three, (int) Math.floorMod(seed ^ n * 5L, 3L));
	}

	// ------------------------------------------------------------------ the food

	private static final String[] COSE = {"PASTA", "LATTE", "PELATI", "RISO", "YOGURT", "CECI", "UOVA", "FARINA"};
	private static final int[] TINTE = {0xE2B85C, 0x5B9BD1, 0xC8412F, 0xF1ECDD, 0xDB7296, 0x5E8F5A, 0xC9A06A, 0xCFC7B2};

	private static void pacco(Disegno d, int x, int which, String date) {
		boolean pale = which == 3 || which == 7;
		d.pieno(x, 6, x + 48, 58, TINTE[which]).cornice(x, 6, x + 48, 58, 0x4A3A2A).scritta(x + 24, 14, COSE[which], pale ? 0x4A3A2A : 0xFFFFFF).pieno(x + 5, 34, x + 43, 48, 0xFBFAF4).scritta(x + 24, 37, date, 0x23272A);
	}

	private static String data(int dayOfYear) {
		int month = Math.floorMod(dayOfYear / 30, 12) + 1;
		return String.format(java.util.Locale.ROOT, "%02d/%02d", dayOfYear % 30 + 1 > 28 ? 28 : dayOfYear % 30 + 1, month);
	}

	/** Three packets with their dates: which goes out first. */
	private static Domanda prima(SplittableRandom rng) {
		List<Integer> kinds = new ArrayList<>(), days = new ArrayList<>();
		while (kinds.size() < 3) {
			int kind = rng.nextInt(COSE.length), day = 30 + rng.nextInt(260);
			if (!kinds.contains(kind) && days.stream().noneMatch(o -> Math.abs(o - day) < 9)) {
				kinds.add(kind);
				days.add(day);
			}
		}
		Disegno d = new Disegno(64);
		int first = 0;
		for (int k = 0; k < 3; k++) {
			pacco(d, 10 + 58 * k, kinds.get(k), data(days.get(k)));
			first = days.get(k) < days.get(first) ? k : first;
		}
		List<Component> answers = kinds.stream().map(k -> t("scadenze.cosa." + k)).toList();
		return new Domanda(List.of(t("scadenze.prima")), d, answers, Quesiti.una(first));
	}

	/** One packet, the date of today and what is printed before its own: whether it is still given. */
	private static Domanda siDa(SplittableRandom rng) {
		boolean strict = rng.nextBoolean(), past = rng.nextInt(3) > 0;
		int today = 60 + rng.nextInt(220), off = past ? -(3 + rng.nextInt(10)) : 5 + rng.nextInt(40), kind = strict ? rng.nextBoolean() ? 4 : 1 : new int[] {0, 2, 3, 5, 7}[rng.nextInt(5)];
		Disegno d = new Disegno(64);
		pacco(d, 66, kind, data(today + off));
		d.scritta(33, 20, data(today), 0x23272A).cornice(10, 14, 56, 34, 0x8A8F92);
		return new Domanda(List.of(t("scadenze." + (strict ? "entro" : "preferibile"), data(today + off), data(today))), d, List.of(t("scadenze.si"), t("scadenze.spiega"), t("scadenze.no")), Quesiti.una(!past ? 0 : strict ? 2 : 1));
	}

	// ------------------------------------------------------------------ the volunteers

	/** A word said by the letters of the towns. */
	static String sillabata(String word) {
		StringBuilder out = new StringBuilder();
		for (char c : word.toCharArray()) {
			for (String town : CITTA.split(" ")) {
				if (town.charAt(0) == c) {
					out.append(out.isEmpty() ? "" : ", ").append(town);
				}
			}
		}
		return out.toString();
	}

	private static Domanda radio(String word, SplittableRandom rng) {
		List<String> three = new ArrayList<>(List.of(word));
		while (three.size() < 3) {
			String w = PAROLE.get(rng.nextInt(PAROLE.size()));
			if (!three.contains(w) && Math.abs(w.length() - word.length()) <= 1) {
				three.add(w);
			}
		}
		return giro(List.of(t("radio", sillabata(word))), null, three.stream().map(w -> (Component) Component.literal(w)).toList(), rng.nextInt(3));
	}

	/** So many on the list, so many on the grass: how many are missing. */
	private static Domanda appello(SplittableRandom rng) {
		int here = 14 + rng.nextInt(9), missing = rng.nextInt(4), list = here + missing;
		Disegno d = new Disegno(64);
		d.pieno(0, 48, 180, 64, 0x8FAE6A).pieno(84, 2, 96, 14, 0x1F8A4C).pieno(89, 14, 91, 20, 0x9AA1A4);
		int[] shirts = {0x3A6FB4, 0xC2392E, 0xE2B85C, 0x5E8F5A, 0x7C5A9A, 0xE07B2C};
		for (int k = 0; k < here; k++) {
			int row = k % 2, x = 10 + (k / 2) * 14 + row * 7, y = 24 + row * 14 + k * 5 % 3;
			d.pieno(x, y + 6, x + 8, y + 17, shirts[(k * 5 + here) % 6]).pieno(x + 2, y, x + 6, y + 5, new int[] {0xE0B48E, 0xB88660, 0xCFA078}[k % 3]);
		}
		List<Component> three = new ArrayList<>(List.of(manca(missing)));
		for (int off = 1; three.size() < 3; off++) {
			int v = missing + (off % 2 == 0 ? -off / 2 : (off + 1) / 2);
			if (v >= 0 && v != missing) {
				three.add(manca(v));
			}
		}
		return giro(List.of(t("appello", list)), d, three, rng.nextInt(3));
	}

	private static Component manca(int n) {
		return n == 0 ? t("appello.nessuno") : n == 1 ? t("appello.uno") : t("appello.mancano", n);
	}

	/** What goes up from a slope: smoke, mist, the dust of a tractor. */
	private static Domanda vedetta(long seed, int n, SplittableRandom rng) {
		int what = Quesiti.pesca(3, seed, n), x = 50 + rng.nextInt(80);
		Disegno d = new Disegno(64);
		d.pieno(0, 0, 180, 64, 0xA9CCE3).poligono(0x6E8F5C, 0, 64, 0, 44, 40, 26, 84, 36, 128, 18, 180, 40, 180, 64).poligono(0x587A4A, 0, 64, 0, 54, 60, 44, 120, 52, 180, 46, 180, 64);
		switch (what) {
			case 0 -> { // it begins at a point, goes up dark, leans with the wind
				for (int k = 0; k < 9; k++) {
					int wide = 3 + k * 2, y = 44 - k * 5, at = x + k * k / 3;
					d.pieno(at - wide / 2, y - 6, at + wide / 2 + 1, y, k < 3 ? 0x4A4A4C : k < 6 ? 0x6E6E70 : 0x8E8E90);
				}
				d.pieno(x - 2, 43, x + 3, 46, 0xE8742C);
			}
			case 1 -> { // flat, white, along the valley
				for (int k = 0; k < 5; k++) {
					d.pieno(8 + 30 * k, 38 - k % 2 * 4, 50 + 30 * k, 45 - k % 2 * 3, 0xEEF3F6);
				}
			}
			default -> { // low, the colour of the earth, behind something that moves
				for (int k = 0; k < 6; k++) {
					d.pieno(x - 10 * k - 8, 50 - k, x - 10 * k + 2, 56, k % 2 == 0 ? 0xCDB58A : 0xBFA67A);
				}
				d.pieno(x + 4, 48, x + 14, 54, 0xC2392E).pieno(x + 5, 53, x + 9, 57, 0x232527).pieno(x + 11, 54, x + 14, 57, 0x232527);
			}
		}
		return new Domanda(List.of(t("vedetta")), d, List.of(t("vedetta.0"), t("vedetta.1"), t("vedetta.2")), Quesiti.una(what));
	}
}
