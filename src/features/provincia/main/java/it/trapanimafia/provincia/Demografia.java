package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.TreeMap;

/**
 * Who lives in the towns of the province (phase 20 [PV-16, PV-29, PV-30]): a cycle of the calendar is a year, and every day somebody is born, somebody dies, somebody leaves for the
 * north or for a town of the coast, somebody comes back. From this come the homes that stay shut, the shops with the shutter down, how the children of the primary school are put
 * together, how many days a week there is a doctor, whether the counter of the bank is still there. It begins from the registered people of each comune ({@link Comuni}); the
 * rates are the game's own, in the direction of the real ones, and nothing here judges who goes or who stays. The rules for the classes are those of the DPR 81/2009: fifteen
 * children, ten on the islands and in the mountains, several years together from eight to eighteen. Pure.
 */
public final class Demografia {
	/** Mutable, saved as it is. */
	public static final class Dati {
		public TreeMap<String, Vita> paesi = new TreeMap<>();
	}

	/** The people of a comune. Mutable, saved as it is. */
	public static final class Vita {
		public int abitanti;
		/** What has happened since the cycle began. */
		public int nati, morti, partiti, arrivati;
		/** How many there were at the end of each of the last cycles, the latest last. */
		public List<Integer> storia = new ArrayList<>();
		/** Of a thousand homes, and of a thousand shops, how many are shut for good. */
		public double case_, botteghe;
		/** The children of the primary school, year by year of it, and the classes they make: whole, of several years together, by exception. */
		public int[] alunni = new int[5];
		public int classi, pluriclassi, deroghe;
		/** How many have signed so that the classes stay whole next September. */
		public int firme;
		/** The family doctors there are, out of those there should be; until when one is waited for, or null. */
		public int medici, medici_dovuti;
		public Long attesa;
		/** Since when the counter of the bank is shut, or null when it is open. */
		public Long banca;
	}

	/** How the children of a school are put together: whole classes, several years together, classes under the least number allowed all the same. */
	public record Classi(int intere, int insieme, int deroghe) {
	}

	/** How many cycles are remembered. */
	static final int STORIA = 12;
	/** The day the school year begins: the first of September of the calendar. */
	static final int SETTEMBRE = 19;
	/** Where one goes to live, and from where one comes back; what shops open and shut (keys of the texts). */
	static final List<String> METE = List.of("torino", "milano", "bologna", "genova", "modena", "germania", "belgio", "palermo");
	static final List<String> BOTTEGHE = List.of("ferramenta", "merceria", "fruttivendolo", "calzolaio", "cartoleria", "barbiere", "elettrodomestici", "macelleria", "sarta", "fioraio");
	/** How many people a doctor looks after; under how many people the post office opens three days in six. */
	private static final int PAZIENTI = 1_300, POSTA_PIENA = 3_000;

	private Demografia() {
	}

	// ------------------------------------------------------------------ the beginning

	static void inizia(StatoProvincia s) {
		for (Comuni.Profilo c : Comuni.all()) {
			SplittableRandom rng = Amministrazione.rng(c, 16);
			Vita v = new Vita();
			int w = c.problema(Problema.SPOPOLAMENTO);
			v.abitanti = c.abitanti();
			// the years before: as many more as the town has been losing since, the oldest first
			double lost = anno(c) / 1000.0;
			for (int k = STORIA; k > 0; k--) {
				v.storia.add((int) Math.round(c.abitanti() * Math.pow(1 + lost, k) * (1 + rng.nextDouble(-0.0015, 0.0015))));
			}
			v.case_ = decimo(caseObiettivo(s, c, v));
			v.botteghe = decimo(botteghe(s, c));
			for (int k = 0; k < 5; k++) {
				v.alunni[k] = (int) Math.round(c.abitanti() * 0.0069 * rng.nextDouble(0.82, 1.18));
			}
			v.medici_dovuti = Math.max(1, Math.round(c.abitanti() / (float) PAZIENTI));
			v.medici = v.medici_dovuti;
			if (w >= 2 && rng.nextInt(100) < 45) {
				v.medici--;
				v.attesa = s.giorno + rng.nextInt(6, 40);
			}
			if (c.abitanti() < 2_000 && rng.nextInt(100) < 60) {
				v.banca = s.giorno;
			}
			forma(c, v);
			s.demografia.paesi.put(c.id(), v);
		}
	}

	/** By how many in a thousand a comune has been losing people, year after year: what the days to come do too, more or less. */
	private static double anno(Comuni.Profilo c) {
		return new double[] {-3, 4, 10, 15}[c.problema(Problema.SPOPOLAMENTO)];
	}

	/** Of a thousand homes, how many end up shut when things stay as they are. */
	private static double caseObiettivo(StatoProvincia s, Comuni.Profilo c, Vita v) {
		double lost = Math.max(0, 1 - v.abitanti / (double) c.abitanti());
		return Math.clamp(130 + 78 * c.problema(Problema.SPOPOLAMENTO) + (50 - s.paesi.get(c.id()).indice(Problema.SPOPOLAMENTO)) * 1.8 + lost * 700 - 4 * s.rinascita.finite(c.id()), 60, 560);
	}

	private static double botteghe(StatoProvincia s, Comuni.Profilo c) {
		return Math.clamp(80 + 95 * c.problema(Problema.SPOPOLAMENTO) + (50 - s.paesi.get(c.id()).indice(Problema.SPOPOLAMENTO)) * 2.4, 30, 560);
	}

	// ------------------------------------------------------------------ a day more

	private static double decimo(double v) {
		return Math.round(v * 10) / 10.0;
	}

	/** How many of something that happens so many times on average. */
	private static int quanti(SplittableRandom rng, double mean) {
		if (mean > 40) {
			double u = 0;
			for (int k = 0; k < 12; k++) {
				u += rng.nextDouble();
			}
			return (int) Math.max(0, Math.round(mean + (u - 6) * Math.sqrt(mean)));
		}
		double stop = Math.exp(-mean), p = 1;
		int n = -1;
		do {
			n++;
			p *= rng.nextDouble();
		} while (p > stop);
		return n;
	}

	static void avanza(StatoProvincia s, long day) {
		int cycle = CityCalendar.cycleDay(day);
		if (cycle == 0) {
			bilancio(s, day);
		}
		Map<String, Integer> inside = new LinkedHashMap<>();
		for (Comuni.Profilo c : Comuni.all()) {
			Vita v = s.demografia.paesi.get(c.id());
			SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 0x9E3779B97F4A7C15L ^ c.id().hashCode() * 0x5B07L));
			int w = c.problema(Problema.SPOPOLAMENTO);
			double index = s.paesi.get(c.id()).indice(Problema.SPOPOLAMENTO), people = v.abitanti / 1000.0 / CityCalendar.CYCLE;
			int born = quanti(rng, people * 6.6), dead = Math.min(v.abitanti, quanti(rng, people * (11 + 1.1 * w)));
			int leave = Math.min(v.abitanti - dead, quanti(rng, people * Math.max(1, 6 + 2.6 * w + (50 - index) * 0.09)));
			int come = quanti(rng, people * Math.max(0.6, 7.2 - 1.2 * w + (index - 50) * 0.05));
			if (born > 0 && v.nati == 0 && c.abitanti() <= 3_800) {
				boolean girl = rng.nextBoolean();
				s.fatto(day, c.id(), "nascita", NameBank.firstName(girl, 1, rng), girl ? "1" : "0");
			}
			v.nati += born;
			v.morti += dead;
			v.partiti += leave;
			v.arrivati += come;
			v.abitanti += born - dead - leave + come;
			// some of those who leave stop in a town of the province with more work
			int near = 0;
			for (int k = 0; k < leave; k++) {
				near += rng.nextInt(100) < 30 ? 1 : 0;
			}
			inside.merge(c.id(), near, Integer::sum);
			racconta(s, c, v, rng, day, leave, come);
			v.case_ = decimo(v.case_ + (caseObiettivo(s, c, v) - v.case_) * 0.05);
			botteghe(s, c, v, rng, day);
			medico(s, c, v, rng, day);
			banca(s, c, v, rng, day);
			if (cycle == SETTEMBRE) {
				scuola(s, c, v, rng, day);
			}
		}
		// where they stop: the larger and the livelier the town, the more of them
		double all = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			all += attrae(c);
		}
		SplittableRandom rng = new SplittableRandom(day * 0xD6E8FEB86659FD93L ^ 0x5B08L);
		for (Map.Entry<String, Integer> e : inside.entrySet()) {
			for (int k = 0; k < e.getValue(); k++) {
				double at = rng.nextDouble() * all;
				for (Comuni.Profilo c : Comuni.all()) {
					at -= attrae(c);
					if (at < 0) {
						Vita v = s.demografia.paesi.get(c.id());
						v.arrivati++;
						v.abitanti++;
						break;
					}
				}
			}
		}
	}

	private static double attrae(Comuni.Profilo c) {
		return c.abitanti() * (3.4 - c.problema(Problema.SPOPOLAMENTO));
	}

	/** The end of a year: the numbers are written down, and the province looks at them. */
	private static void bilancio(StatoProvincia s, long day) {
		int born = 0, dead = 0, all = 0, before = 0;
		for (Vita v : s.demografia.paesi.values()) {
			born += v.nati;
			dead += v.morti;
			all += v.abitanti;
			before += v.storia.isEmpty() ? v.abitanti : v.storia.getLast();
			v.storia.add(v.abitanti);
			while (v.storia.size() > STORIA) {
				v.storia.removeFirst();
			}
			v.nati = v.morti = v.partiti = v.arrivati = 0;
		}
		if (born > 0) {
			s.fatto(day, "trapani", "bilancio", String.valueOf(born), String.valueOf(dead), String.valueOf(Math.abs(all - before)), all < before ? "0" : "1");
		}
	}

	/** In a small town a family that goes, or one that comes back, is something everybody talks of. */
	private static void racconta(StatoProvincia s, Comuni.Profilo c, Vita v, SplittableRandom rng, long day, int leave, int come) {
		if (c.abitanti() > 11_000 || c.problema(Problema.SPOPOLAMENTO) == 0) {
			return;
		}
		int roll = rng.nextInt(1000);
		if (leave > 0 && roll < 17) {
			s.fatto(day, c.id(), "famiglia_parte", String.valueOf(rng.nextInt(3, 6)), METE.get(rng.nextInt(METE.size())));
		} else if (come > 0 && roll >= 985) {
			s.fatto(day, c.id(), "famiglia_torna", String.valueOf(rng.nextInt(6, 31)), METE.get(rng.nextInt(METE.size())));
		}
	}

	/** How many shops a town has, for the count of those that shut. */
	private static int quante(Comuni.Profilo c) {
		return Math.max(14, c.abitanti() / 85);
	}

	private static void botteghe(StatoProvincia s, Comuni.Profilo c, Vita v, SplittableRandom rng, long day) {
		int before = (int) (v.botteghe * quante(c) / 1000);
		v.botteghe += (botteghe(s, c) - v.botteghe) * 0.05 + rng.nextDouble(-1.6, 1.6);
		v.botteghe = decimo(Math.clamp(v.botteghe, 20, 600));
		int now = (int) (v.botteghe * quante(c) / 1000);
		if (now != before && c.abitanti() < 13_000 && rng.nextInt(100) < 20) {
			s.fatto(day, c.id(), now > before ? "negozio_chiude" : "negozio_apre", BOTTEGHE.get(rng.nextInt(BOTTEGHE.size())));
		}
	}

	/** Doctors retire, and where few want to go somebody comes only after a long time: until then it is two days a week. */
	private static void medico(StatoProvincia s, Comuni.Profilo c, Vita v, SplittableRandom rng, long day) {
		if (v.attesa != null && day >= v.attesa) {
			v.attesa = null;
			v.medici = v.medici_dovuti;
			if (c.abitanti() < 15_000) {
				s.fatto(day, c.id(), "medico_arriva", rng.nextBoolean() ? "1" : "0");
			}
		} else if (v.attesa == null && rng.nextInt(10_000) < 16 * Math.min(5, v.medici_dovuti)) {
			v.medici--;
			v.attesa = day + rng.nextInt(5, 12) + 9L * c.problema(Problema.SPOPOLAMENTO) + (c.isola() ? 10 : 0);
			if (c.abitanti() < 15_000) {
				s.fatto(day, c.id(), "medico_pensione", String.valueOf(rng.nextInt(28, 43)));
			}
		}
	}

	private static void banca(StatoProvincia s, Comuni.Profilo c, Vita v, SplittableRandom rng, long day) {
		if (c.abitanti() > 11_000) {
			return;
		}
		double index = s.paesi.get(c.id()).indice(Problema.SPOPOLAMENTO);
		if (v.banca == null && index < 50 && rng.nextInt(1000) < 5) {
			v.banca = day;
			s.fatto(day, c.id(), "sportello_chiude");
		} else if (v.banca != null && day - v.banca > 12 && index > 54 && c.abitanti() > 1_800 && rng.nextInt(1000) < 12) {
			v.banca = null;
			s.fatto(day, c.id(), "sportello_riapre");
		}
	}

	// ------------------------------------------------------------------ the school

	/** The least children of a class: fifteen, ten on the islands and in the mountains. */
	static int minimo(Comuni.Profilo c) {
		return c.isola() || c.quota() >= 600 ? 10 : 15;
	}

	/** How so many children a year are put together: a year alone when it reaches the number, else with the next ones up to eighteen, else by exception. */
	public static Classi classi(int[] each, int least) {
		int whole = 0, together = 0, exceptions = 0;
		for (int i = 0; i < each.length; ) {
			if (each[i] == 0) {
				i++;
			} else if (each[i] >= least) {
				whole += (each[i] + 25) / 26;
				i++;
			} else {
				int sum = each[i], years = 1;
				while (i + years < each.length && each[i + years] < least && sum + each[i + years] <= 18) {
					sum += each[i + years];
					years++;
				}
				if (years > 1) {
					together++;
				} else {
					whole++;
				}
				exceptions += years == 1 || sum < 8 ? 1 : 0;
				i += years;
			}
		}
		return new Classi(whole, together, exceptions);
	}

	private static void forma(Comuni.Profilo c, Vita v) {
		Classi q = classi(v.alunni, minimo(c));
		v.classi = q.intere();
		v.pluriclassi = q.insieme();
		v.deroghe = q.deroghe();
	}

	/** September: the fifth goes, the first comes, and the classes are made again. */
	private static void scuola(StatoProvincia s, Comuni.Profilo c, Vita v, SplittableRandom rng, long day) {
		int together = v.pluriclassi;
		double change = v.storia.isEmpty() ? 1 : Math.clamp(v.abitanti / (double) v.storia.getLast(), 0.93, 1.05);
		for (int k = 4; k > 0; k--) {
			v.alunni[k] = (int) Math.round(v.alunni[k - 1] * change);
		}
		v.alunni[0] = (int) Math.round(v.abitanti * 0.0067 * rng.nextDouble(0.8, 1.22));
		forma(c, v);
		if (v.firme > 0 && v.pluriclassi > 0) {
			// the signatures of last year: every year keeps a classroom of its own, by exception
			s.fatto(day, c.id(), "scuola_salva", String.valueOf(v.firme));
			v.classi += 2 * v.pluriclassi;
			v.deroghe += v.pluriclassi;
			v.pluriclassi = 0;
			v.firme = 0;
			return;
		}
		v.firme = 0;
		if (v.pluriclassi > together) {
			s.fatto(day, c.id(), "scuola_pluriclasse", String.valueOf(alunni(v)));
		} else if (v.pluriclassi < together) {
			s.fatto(day, c.id(), "scuola_classe", String.valueOf(alunni(v)));
		} else if (v.deroghe > 0 && rng.nextInt(100) < 45) {
			s.fatto(day, c.id(), "scuola_deroga", String.valueOf(v.alunni[0]));
		}
	}

	// ------------------------------------------------------------------ what one asks

	public static Vita di(StatoProvincia s, String comune) {
		return s.demografia.paesi.get(comune);
	}

	public static int alunni(Vita v) {
		int n = 0;
		for (int k : v.alunni) {
			n += k;
		}
		return n;
	}

	/** How many more, or fewer, than at the end of the last cycle. */
	public static int saldo(Vita v) {
		return v.storia.isEmpty() ? 0 : v.abitanti - v.storia.getLast();
	}

	/** What the services that are missing weigh on whether one stays in a town: added to where its index goes. */
	static double spinta(StatoProvincia s, Comuni.Profilo c) {
		Vita v = di(s, c.id());
		return v == null ? 0 : (v.medici < v.medici_dovuti ? -3 : 0) + (v.banca != null ? -2 : 0) - Math.min(3, v.pluriclassi) + Math.min(9, 1.6 * s.rinascita.finite(c.id()));
	}

	/** Of a thousand homes, how many are opened only for the holidays: by the sea. */
	public static int seconde(Comuni.Profilo c) {
		return c.costa() ? 45 + 80 * c.problema(Problema.TURISMO) : 25;
	}

	/** Whether a second home is open on a day: in the summer nearly all, at Easter and at Christmas some, now and then on a Sunday. */
	public static boolean seconda(long seed, long day) {
		int m = Tempo.mese(day), cycle = CityCalendar.cycleDay(day);
		int share = m == 8 ? 95 : m == 7 ? 82 : m == 6 || m == 9 ? 45 : Math.abs(cycle - CityCalendar.EASTER_DAY) <= 1 ? 40 : DailyEvents.christmas(day) ? 30 : CityCalendar.weekday(day) >= 5 ? 9 : 2;
		return Math.floorMod(CityHash.mix(seed ^ 0x5EC0L), 100L) < share;
	}

	/** Of a hundred of the young, from nineteen to thirty-five, how many live elsewhere and come back for the holidays. */
	public static int lontani(Comuni.Profilo c) {
		return 9 + 13 * c.problema(Problema.SPOPOLAMENTO);
	}

	/** Whether those who live elsewhere are back: in August, and between Christmas and the new year. */
	public static boolean tornati(long day) {
		return Tempo.mese(day) == 8 || DailyEvents.christmas(day);
	}

	/** Of a thousand shops, how many have the shutter down on a day: those shut for good, and by the sea those that wait for the season. */
	public static int serrande(StatoProvincia s, Comuni.Profilo c, long day) {
		return (int) di(s, c.id()).botteghe + stagionali(c, day);
	}

	/** Of a thousand shops by the sea, how many are shut until Easter. */
	public static int stagionali(Comuni.Profilo c, long day) {
		int m = Tempo.mese(day);
		return c.costa() && (m >= 11 || m <= 3) ? 105 * c.problema(Problema.TURISMO) : 0;
	}

	/** Whether a place of the map by the sea is one of those that shut from November to Easter: most of the ice-cream shops, many of the rest that live on who comes for the sea. */
	public static boolean stagionale(Comuni.Profilo c, PoiKind kind, long ref, long day) {
		if (stagionali(c, day) == 0) {
			return false;
		}
		int share = switch (kind) {
			case ICE_CREAM, BEACH_RESORT -> 27;
			case GIFT, TRAVEL_AGENCY, BICYCLE -> 23;
			case RESTAURANT, FAST_FOOD, PUB, CRAFT, CLOTHES, SHOES -> 14;
			case HOTEL, GUEST_HOUSE -> 16;
			default -> 0;
		};
		return Math.floorMod(CityHash.mix(ref ^ 0x57A6L), 100L) < share * c.problema(Problema.TURISMO);
	}

	/** Whether the surgery of a town is open on a day: every weekday, or two days in the week while a doctor is waited for. */
	public static boolean ambulatorio(StatoProvincia s, Comuni.Profilo c, long day) {
		int wd = CityCalendar.weekday(day);
		if (wd >= 5 || CityCalendar.holiday(day)) {
			return false;
		}
		Vita v = di(s, c.id());
		return v.medici > 0 || giorni(c)[0] == wd || giorni(c)[1] == wd;
	}

	/** The two days of the week of the doctor who stands in. */
	public static int[] giorni(Comuni.Profilo c) {
		int first = Math.floorMod(c.id().hashCode(), 3);
		return new int[] {first, first + 2};
	}

	/** Whether the post office of a town opens on a day: every day but Sunday, or three days in six in the smallest. */
	public static boolean posta(Comuni.Profilo c, long day) {
		int wd = CityCalendar.weekday(day);
		return wd != 6 && !CityCalendar.holiday(day) && (c.abitanti() >= POSTA_PIENA || wd % 2 == 0);
	}

	public static boolean postaRidotta(Comuni.Profilo c) {
		return c.abitanti() < POSTA_PIENA;
	}

	/** The day of the week on which the counter on wheels comes, where the bank has shut its own. */
	public static int sportelloMobile(Comuni.Profilo c) {
		return Math.floorMod(c.id().hashCode() / 7, 5);
	}

	/** Whether the counter on wheels is in the square of a town on a day. */
	public static boolean bancaMobile(StatoProvincia s, Comuni.Profilo c, long day) {
		return di(s, c.id()).banca != null && CityCalendar.weekday(day) == sportelloMobile(c) && !CityCalendar.holiday(day);
	}

	/** The town of a zone whose chemist is on duty at night and on the holidays: each in its turn, a week each. */
	public static Comuni.Profilo farmacia(String zone, long day) {
		List<Comuni.Profilo> towns = Comuni.all().stream().filter(c -> c.zona().equals(zone)).toList();
		return towns.get((int) Math.floorMod(Math.floorDiv(day, 7L), (long) towns.size()));
	}
}
