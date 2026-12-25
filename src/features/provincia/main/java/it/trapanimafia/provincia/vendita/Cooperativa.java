package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The cooperative of who grows (phase 25 [IT-32]), a section in every town with a shop of the consortium: one brings what one has grown, is paid a part of it at once and the rest at the end of the year, by
 * how the year has gone and by how much one has brought. In the assembly everybody has one vote, who brings a hundred quintals and who brings one. The members are people of the town, each with their own
 * head. Not to be confused with the cooperative of the confiscated land, where there is never money for anybody. Saved as its fields; money in cents. Pure.
 */
public final class Cooperativa {
	/** The day of the cycle of the assembly, from when one can talk about it, the hours, when hands are counted. */
	public static final int ASSEMBLEA = 18, SE_NE_PARLA = 11;
	public static final double DALLE = 18, CONTA = 19.4, ALLE = 20;
	/** How many members there are besides who plays, with how many of them one can talk before an assembly. */
	public static final int ALTRI = 9, PAROLE = 3;
	/** What a member is like: the one with two rows of vines, the old one, the young one, the one with the large farm. */
	public static final String[] INDOLI = {"piccolo", "anziano", "giovane", "grande"};
	/** What can be bought together, in the order in which it is proposed. */
	public static final List<String> OPERE = List.of("cella", "pannelli", "furgone", "etichette");
	/** How many in a hundred of each kind of member are for: paying more at once, buying something, putting more aside. */
	private static final int[][] FAVOREVOLI = {{88, 40, 28}, {24, 18, 92}, {62, 94, 44}, {30, 66, 38}};

	/** A member who is not a player: who they are, what they are like; whether somebody has spoken to them, and whom they will vote with. */
	public static final class Membro {
		public String id = "", nome = "", con = "";
		public int indole;
		public boolean sentito;
	}

	/** A player who is one. */
	public static final class Socio {
		public long quota, conferito, anticipato, saldo, dal;
		/** What they vote on the three proposals: 1 for, -1 against, 0 nothing; with how many they have spoken. */
		public int[] voto = new int[3];
		public int parole;
	}

	/** Something to be told to a player: what, and some figures. */
	public record Fatto(String chi, String che, long a, long b) {
	}

	public String comune = "";
	public List<Membro> altri = new ArrayList<>();
	public Map<String, Socio> soci = new TreeMap<>();
	public long giorno = -1, votata = -1, fondo;
	public int acconto = Tabella.intero("cooperativa.acconto"), riserva = Tabella.intero("cooperativa.riserva");
	public List<String> opere = new ArrayList<>();
	/** The last count: for and against, proposal by proposal; what was proposed. */
	public int[] conta = new int[6];
	public String[] proposte = {"", "", ""};
	/** How the last year ended, in hundredths of what was brought. */
	public int resa;

	public static Cooperativa nuova(String town, long day) {
		Cooperativa c = new Cooperativa();
		c.comune = town;
		c.giorno = day;
		c.fondo = 40_000 + Math.floorMod(CityHash.mix(town.hashCode() * 7L), 60_000L);
		return c;
	}

	private long tiro(long salt, String key) {
		return Math.floorMod(CityHash.mix(comune.hashCode() * 31L + key.hashCode() * 17L + salt * 7_919L), 100L);
	}

	private static long anno(long day) {
		return Math.floorDiv(day, (long) CityCalendar.CYCLE);
	}

	// ------------------------------------------------------------------ the assembly

	/** What is proposed in the assembly of a year: to pay more or less at once, to buy something or to have a supper, to put aside more or less. */
	public String proposta(int k, long day) {
		long year = anno(day);
		return switch (k) {
			case 0 -> acconto <= 50 || acconto < 75 && tiro(year, "acconto") < 60 ? "acconto_su" : "acconto_giu";
			case 1 -> OPERE.stream().filter(o -> !opere.contains(o)).findFirst().orElse("cena");
			default -> riserva <= 20 || riserva < 50 && tiro(year, "riserva") < 55 ? "riserva_su" : "riserva_giu";
		};
	}

	/** Whether one can still talk with the members before the hands are counted. */
	public static boolean seNeParla(long day) {
		int c = CityCalendar.cycleDay(day);
		return c >= SE_NE_PARLA && c <= ASSEMBLEA;
	}

	/** Whether the assembly is on. */
	public static boolean seduta(long day, double hour) {
		return CityCalendar.cycleDay(day) == ASSEMBLEA && hour >= DALLE && hour < ALLE;
	}

	/** Whether a member raises their hand for a proposal. */
	public boolean favorevole(Membro m, int k, long day) {
		Socio friend = soci.get(m.con);
		if (friend != null && friend.voto[k] != 0) {
			return friend.voto[k] > 0;
		}
		int likes = FAVOREVOLI[Math.floorMod(m.indole, FAVOREVOLI.length)][k];
		if (proposta(k, day).endsWith("_giu")) {
			likes = 100 - likes;
		}
		return tiro(anno(day) * 3 + k, m.id) < likes;
	}

	/** One talks to a member about the assembly: some listen, the more the longer one has been there and the more one brings; better face to face than on the telephone. @return whether they will vote with one */
	public boolean parla(String who, Membro m, long day, boolean inPerson) {
		Socio s = soci.get(who);
		if (s == null || m.sentito || s.parole >= PAROLE || !seNeParla(day) || votata == day) {
			return false;
		}
		s.parole++;
		m.sentito = true;
		int listens = (inPerson ? 52 : 30) + (int) Math.min(16, (day - s.dal) / 7) + (s.conferito > 0 ? 12 : 0);
		if (tiro(anno(day) * 11, m.id + who) < listens) {
			m.con = who;
			return true;
		}
		return false;
	}

	/** The hands are counted: one head, one vote; with as many for as against nothing changes. */
	private void vota(long day, List<Fatto> news) {
		votata = day;
		for (int k = 0; k < 3; k++) {
			proposte[k] = proposta(k, day);
			int yes = 0, no = 0;
			for (Membro m : altri) {
				if (favorevole(m, k, day)) {
					yes++;
				} else {
					no++;
				}
			}
			for (Socio s : soci.values()) {
				yes += s.voto[k] > 0 ? 1 : 0;
				no += s.voto[k] < 0 ? 1 : 0;
			}
			conta[k * 2] = yes;
			conta[k * 2 + 1] = no;
		}
		if (conta[0] > conta[1]) {
			acconto += proposte[0].endsWith("_su") ? 5 : -5;
		}
		if (conta[2] > conta[3]) {
			if (OPERE.contains(proposte[1])) {
				opere.add(proposte[1]);
				fondo -= Tabella.cents("cooperativa.opera");
			} else {
				fondo -= 20_000; // the supper
			}
		}
		if (conta[4] > conta[5]) {
			riserva += proposte[2].endsWith("_su") ? 10 : -10;
		}
		for (Map.Entry<String, Socio> e : soci.entrySet()) {
			news.add(new Fatto(e.getKey(), "assemblea", 0, 0));
			e.getValue().voto = new int[3];
			e.getValue().parole = 0;
		}
		for (Membro m : altri) {
			m.sentito = false;
			m.con = "";
		}
	}

	public boolean passata(int k) {
		return conta[k * 2] > conta[k * 2 + 1];
	}

	// ------------------------------------------------------------------ the goods and the money

	/** Somebody comes in with their share. */
	public Socio entra(String who, long day) {
		Socio s = new Socio();
		s.quota = Tabella.cents("cooperativa.quota");
		s.dal = day;
		soci.put(who, s);
		return s;
	}

	/** Goods worth so much are brought. @return what is paid at once */
	public long conferisce(String who, long cents) {
		Socio s = soci.get(who);
		if (s == null || cents <= 0) {
			return 0;
		}
		long now = cents * acconto / 100;
		s.conferito += cents;
		s.anticipato += now;
		return now;
	}

	/** How a year goes, in hundredths of what was brought: the market, and what has been bought together; a debt weighs on it. */
	public int annata(long day) {
		return 92 + (int) (tiro(anno(day), "annata") * 21 / 100) + Tabella.intero("cooperativa.vantaggio") * opere.size() - (fondo < 0 ? 3 : 0);
	}

	/** What a hundred of goods is worth in the end for who has brought it: of a good year a part stays in the reserve, that fills half of a bad one. */
	private double finale(int year) {
		return year >= 100 ? 1 + (year - 100) / 100.0 * (100 - riserva) / 100.0 : 1 - (100 - year) / 100.0 * (fondo > 0 ? 0.5 : 1);
	}

	/** What one would have at the end of the year for what one has brought so far, if it went like that. */
	public long stima(Socio s, int year) {
		return Math.max(0, Math.round(s.conferito * finale(year)) - s.anticipato);
	}

	private void chiude(long day, List<Fatto> news) {
		int year = annata(day);
		resa = year;
		double each = finale(year);
		long others = Tabella.cents("cooperativa.altri");
		for (Map.Entry<String, Socio> e : soci.entrySet()) {
			Socio s = e.getValue();
			others += s.conferito;
			long left = Math.max(0, Math.round(s.conferito * each) - s.anticipato);
			if (s.conferito > 0) {
				s.saldo += left;
				news.add(new Fatto(e.getKey(), "saldo", left, year));
			}
			s.conferito = s.anticipato = 0;
		}
		fondo += year >= 100 ? others * (year - 100) / 100 * riserva / 100 : fondo > 0 ? -Math.min(fondo, others * (100 - year) / 200) : 0;
	}

	/** One goes away: the share comes back, and what one is still owed, as in a poor year. */
	public long esce(String who) {
		Socio s = soci.remove(who);
		return s == null ? 0 : s.quota + s.saldo + Math.max(0, s.conferito * 90 / 100 - s.anticipato);
	}

	/** Lives until a moment: the days gone by with their assemblies and the end of their years. */
	public List<Fatto> fino(long day, double hour) {
		List<Fatto> out = new ArrayList<>();
		for (long d = Math.max(giorno, day - 3L * CityCalendar.CYCLE); d <= day; d++) {
			if (CityCalendar.cycleDay(d) == ASSEMBLEA && votata < d && (d < day || hour >= CONTA)) {
				vota(d, out);
			}
			if (d > giorno && CityCalendar.cycleDay(d) == 0) {
				chiude(d - 1, out);
			}
		}
		giorno = Math.max(giorno, day);
		return out;
	}
}
