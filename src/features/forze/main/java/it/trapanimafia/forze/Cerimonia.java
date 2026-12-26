package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;

import java.util.Locale;

/**
 * The two ceremonies in Piazza Vittorio Veneto, before the monument to the fallen (phase 28 [FA-11, FA-12]): on the 4th of November the flag, the laurel wreath, a silence, a few words, the flowers of the classes; on the 2nd of June the
 * flag, some articles of the Constitution read by who has just turned eighteen, six people of the town who are thanked. Sober both. Who stands where and does what at every moment, by the clock. The square is the real one, the order of the
 * ceremony is of the game. Pure.
 */
public final class Cerimonia {
	public enum Quale {
		NOVEMBRE, GIUGNO;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public enum Momento {
		NIENTE, RADUNO, BANDIERA, CORONA, SILENZIO, PAROLE, ONORI, FIORI, SALUTO
	}

	/** Those who are there, and how many: the platoon, the band of the town, who carries the wreath, the authorities, the teachers and their classes, the young who read, those who are thanked, the club of who did the draft, who looks on, who stops the cars. */
	public enum Parte {
		PICCHETTO(10), BANDA(6), PORTATORI(2), AUTORITA(4), MAESTRA(2), CLASSE(12), LETTORI(6), PREMIATI(6), CONGEDATI(3), PUBBLICO(10), VIGILI(2);

		public final int quanti;

		Parte(int quanti) {
			this.quanti = quanti;
		}

		/** How many of them there are on a day. */
		public int di(Quale q) {
			return switch (this) {
				case PORTATORI -> q == Quale.NOVEMBRE ? quanti : 0;
				case LETTORI, PREMIATI -> q == Quale.GIUGNO ? quanti : 0;
				case CLASSE -> q == Quale.NOVEMBRE ? quanti : quanti / 2;
				case MAESTRA -> q == Quale.NOVEMBRE ? quanti : 1;
				default -> quanti;
			};
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** A place in the square, and the way one looks: 0 north, 1 east, 2 south, 3 west. */
	public record Posto(int x, int z, int verso) {
	}

	/** The monument, that looks north; the pole of the day; where the wreath waits and where it is laid; the lectern; the table of the 2nd of June; the middle of who looks on. */
	public static final int[] MONUMENTO = {139, -98}, ASTA = {133, -103}, ATTESA = {134, -107}, CORONA = {139, -103}, LEGGIO = {146, -104}, TAVOLO = {138, -104}, MEZZO = {139, -107};
	/** From when the things are in the square; when the flag begins to go up and how long it takes. */
	static final double DALLE = 9.3, ALZA = 10, SALE = 0.18;
	private static final double[] NOVEMBRE = {9.4, 10, 10.2, 10.5, 10.95, Double.NaN, 11.2, 11.5, 11.65}, GIUGNO = {9.4, 10, Double.NaN, Double.NaN, 10.2, 10.85, Double.NaN, 11.6, 12.1};
	/** How many of the articles are read, and how many are called: the six, and whoever plays if they have deserved it. */
	public static final int ARTICOLI = 6, CHIAMATE = 7;

	private Cerimonia() {
	}

	/** Which ceremony there is on a day, or null. */
	public static Quale quale(long day) {
		return Ricorrenze.oggi("unita_nazionale", day) ? Quale.NOVEMBRE : Ricorrenze.oggi("repubblica", day) ? Quale.GIUGNO : null;
	}

	private static double[] ore(Quale q) {
		return q == Quale.NOVEMBRE ? NOVEMBRE : GIUGNO;
	}

	/** When a moment begins, or NaN when there is none that day. */
	static double inizio(Quale q, Momento m) {
		return m == Momento.NIENTE ? Double.NaN : ore(q)[m.ordinal() - 1];
	}

	private static double fine(Quale q, Momento m) {
		double[] h = ore(q);
		for (int k = m.ordinal(); k < h.length; k++) {
			if (!Double.isNaN(h[k])) {
				return h[k];
			}
		}
		return h[h.length - 1];
	}

	public static Momento momento(long day, double hour) {
		Quale q = quale(day);
		if (q != null) {
			for (Momento m : Momento.values()) {
				double from = inizio(q, m);
				if (!Double.isNaN(from) && hour >= from && hour < fine(q, m)) {
					return m;
				}
			}
		}
		return Momento.NIENTE;
	}

	/** How far a moment has gone, from 0 to 1. */
	public static double gia(Quale q, Momento m, double hour) {
		return m == Momento.NIENTE ? 0 : Math.clamp((hour - inizio(q, m)) / (fine(q, m) - inizio(q, m)), 0, 1);
	}

	/** How high the flag of the square is on its pole: up at ten, down at sunset. */
	public static double bandiera(long day, double hour) {
		return quale(day) == null ? 0 : Math.clamp(Math.min((hour - ALZA) / SALE, (Orario.tramonto(day) + SALE - hour) / SALE), 0, 1);
	}

	/** Which of the articles is read, or of the names called: from nought, or -1. */
	static int numero(Quale q, Momento m, double hour) {
		return m == Momento.PAROLE && q == Quale.GIUGNO ? Math.min(ARTICOLI - 1, (int) (gia(q, m, hour) * ARTICOLI)) : m == Momento.ONORI ? Math.min(CHIAMATE - 1, (int) (gia(q, m, hour) * CHIAMATE)) : -1;
	}

	/** Whether the wreath is being carried: from 0 where it waits to 1 where it is laid. */
	static double portata(Quale q, Momento m, double hour) {
		return q != Quale.NOVEMBRE || m == Momento.NIENTE || m == Momento.RADUNO || m == Momento.BANDIERA ? 0 : m != Momento.CORONA ? 1 : Math.clamp((gia(q, m, hour) - 0.15) / 0.6, 0, 1);
	}

	/** Which child is before the monument with the flowers, one after the other. */
	static int aiFiori(Quale q, Momento m, double hour) {
		return m == Momento.FIORI ? Math.min(Parte.CLASSE.quanti - 1, (int) (gia(q, m, hour) * Parte.CLASSE.quanti)) : -1;
	}

	// ------------------------------------------------------------------ where

	private static final int[][] PUBBLICO = {{134, -114}, {136, -115}, {138, -114}, {140, -115}, {142, -114}, {144, -115}, {153, -108}, {154, -112}, {126, -110}, {125, -112}};

	/** Where somebody stands at an hour. */
	public static Posto posto(Quale q, Momento m, double hour, Parte p, int k) {
		boolean june = q == Quale.GIUGNO;
		return switch (p) {
			case PICCHETTO -> new Posto(130 - k / 5 * 2, -105 - k % 5, 1);
			case BANDA -> new Posto(151 + k / 3, -105 - k % 3 * 2, 3);
			case PORTATORI -> {
				double t = portata(q, m, hour);
				boolean back = m == Momento.PAROLE && gia(q, m, hour) > 0.3 || m == Momento.FIORI || m == Momento.SALUTO;
				int side = k == 0 ? -1 : 1;
				yield t < 0.02 || back ? new Posto(ATTESA[0] + side, ATTESA[1], 2) : new Posto(CORONA[0] + side, CORONA[1] - 1, 2);
			}
			case AUTORITA -> {
				if (m == Momento.PAROLE && !june && k == 1 && gia(q, m, hour) < 0.55) {
					yield new Posto(LEGGIO[0], LEGGIO[1] + 1, 0);
				}
				yield june ? new Posto(k < 2 ? 138 + 2 * k : k == 2 ? 136 : 142, -103, 0) : new Posto(136 + 2 * k, -108, 2);
			}
			case MAESTRA -> new Posto(k == 0 ? 129 : 149, -112, 2);
			case CLASSE -> {
				if (k == aiFiori(q, m, hour)) {
					yield new Posto(137 + k % 3 * 2 - (k % 3 == 1 ? 1 : 0), -104, 2); // on either side of the wreath
				}
				if (m == Momento.PAROLE && !june && k == 7 && gia(q, m, hour) >= 0.55) {
					yield new Posto(LEGGIO[0], LEGGIO[1] + 1, 0);
				}
				yield new Posto((k < 6 ? 130 : 145) + k % 3, -111 - k % 6 / 3, 2);
			}
			case LETTORI -> k == numero(q, m, hour) && m == Momento.PAROLE ? new Posto(LEGGIO[0], LEGGIO[1] + 1, 0) : new Posto(148 + k % 2, -104 - k, 3);
			case PREMIATI -> k == numero(q, m, hour) && m == Momento.ONORI ? new Posto(139, -106, 2) : new Posto(134 + 2 * k, -109, 2);
			case CONGEDATI -> new Posto(137 + 2 * k, june ? -112 : -111, 2);
			case PUBBLICO -> new Posto(PUBBLICO[k][0], PUBBLICO[k][1], k < 6 ? 2 : k < 8 ? 3 : 1);
			case VIGILI -> k == 0 ? new Posto(120, -78, 2) : new Posto(168, -90, 1);
		};
	}

	// ------------------------------------------------------------------ how

	/** What they wear for it; null for their own clothes. */
	public static Abito abito(Parte p, int k) {
		return switch (p) {
			case PICCHETTO, PORTATORI -> Abito.BERSAGLIERE;
			case BANDA -> Abito.BANDISTA;
			case AUTORITA -> k == 0 ? Abito.SINDACO : k == 2 ? Abito.BERSAGLIERE : Abito.ABITO_SCURO;
			case VIGILI -> Abito.VIGILE;
			default -> null;
		};
	}

	public static Accessorio testa(Parte p, int k) {
		return switch (p) {
			case PICCHETTO, PORTATORI -> Accessorio.CAPPELLO_PIUMATO;
			case BANDA -> Accessorio.BERRETTO_BANDA;
			case AUTORITA -> k == 2 ? Accessorio.CAPPELLO_PIUMATO : null;
			case CONGEDATI -> k == 1 ? null : Accessorio.COPPOLA;
			case VIGILI -> Accessorio.BERRETTO_VIGILE;
			default -> null;
		};
	}

	/** What is in the right hand and in the left. */
	public static Accessorio[] mani(Quale q, Momento m, double hour, Parte p, int k) {
		return switch (p) {
			case BANDA -> k == 2 ? new Accessorio[] {Accessorio.MAZZA, Accessorio.GRANCASSA} : k == 5 ? new Accessorio[] {Accessorio.BACCHETTA, Accessorio.TAMBURO} : new Accessorio[] {k == 0 ? Accessorio.TROMBA : k == 3 ? Accessorio.FLICORNO_BASSO : Accessorio.CLARINETTO, null};
			case CLASSE -> new Accessorio[] {q == Quale.NOVEMBRE && k >= aiFiori(q, m, hour) && (m == Momento.FIORI || m == Momento.PAROLE) ? Accessorio.BOUQUET : m == Momento.SILENZIO || m == Momento.FIORI ? null : Accessorio.BANDIERINA_CARTA, null};
			case LETTORI -> new Accessorio[] {Accessorio.OPUSCOLO, null};
			default -> new Accessorio[] {null, null};
		};
	}

	/** Whether the band plays: when the wreath is carried, and at the end of the 2nd of June. */
	static boolean suona(Quale q, Momento m) {
		return m == Momento.CORONA || m == Momento.SALUTO && q == Quale.GIUGNO;
	}

	/** What they do. */
	public static Gesto gesto(Quale q, Momento m, double hour, Parte p, int k) {
		boolean stand = m == Momento.BANDIERA || m == Momento.SILENZIO;
		return switch (p) {
			case PICCHETTO -> m == Momento.BANDIERA || m == Momento.CORONA ? Gesto.SALUTO_MILITARE : Gesto.SULL_ATTENTI;
			case PORTATORI -> {
				double t = portata(q, m, hour);
				yield m == Momento.CORONA && t > 0 && t < 1 ? Gesto.PORTA : m == Momento.CORONA && t >= 1 ? Gesto.SALUTO_MILITARE : Gesto.SULL_ATTENTI;
			}
			case BANDA -> !suona(q, m) ? stand ? Gesto.SULL_ATTENTI : null : k == 0 ? Gesto.TROMBA : k == 2 ? Gesto.GRANCASSA : k == 3 ? Gesto.FLICORNO : k == 5 ? Gesto.TAMBURO : Gesto.CLARINETTO;
			case AUTORITA -> k == 2 && m == Momento.BANDIERA ? Gesto.SALUTO_MILITARE : stand ? Gesto.SULL_ATTENTI : k == 1 && posto(q, m, hour, p, k).verso() == 0 && m == Momento.PAROLE ? Gesto.CHIACCHIERA : m == Momento.ONORI && k == 0 ? Gesto.APPLAUDE : Gesto.MANI_DIETRO;
			case CLASSE -> k == aiFiori(q, m, hour) ? Gesto.PORTA : m == Momento.BANDIERA || m == Momento.SALUTO ? Gesto.AGITA : m == Momento.SILENZIO ? Gesto.SULL_ATTENTI : null;
			case MAESTRA -> stand ? Gesto.SULL_ATTENTI : Gesto.BRACCIA_CONSERTE;
			case LETTORI -> k == numero(q, m, hour) && m == Momento.PAROLE ? Gesto.LEGGE : null;
			case PREMIATI -> m == Momento.ONORI ? k == numero(q, m, hour) ? Gesto.SULL_ATTENTI : Gesto.APPLAUDE : Gesto.MANI_DIETRO;
			case CONGEDATI, PUBBLICO -> stand ? Gesto.SULL_ATTENTI : m == Momento.ONORI || m == Momento.SALUTO && q == Quale.GIUGNO ? Gesto.APPLAUDE : k % 3 == 0 ? Gesto.MANI_DIETRO : k % 3 == 1 ? Gesto.BRACCIA_CONSERTE : null;
			case VIGILI -> Gesto.BRACCIA_CONSERTE;
		};
	}

	/** Which of those who serve at the barracks are in the square, by their number there: they are not in the yard meanwhile. */
	public static boolean inPiazza(int number, long day, double hour) {
		Quale q = quale(day);
		return q != null && hour >= 9.2 && hour < ore(q)[8] + 0.2 && numeroPicchetto(number) >= 0;
	}

	/** Their place among those of the square: the platoon first, then who carries the wreath, then who commands; -1 for who stays in. */
	static int numeroPicchetto(int number) {
		return number == 0 ? 12 : number >= 7 && number < 19 ? number - 7 : -1;
	}

	/** A day on which nobody jokes there. */
	public static boolean sobria(long day, double hour) {
		Momento m = momento(day, hour);
		return m != Momento.NIENTE && CityCalendar.cycleDay(day) == Ricorrenze.di("unita_nazionale").giorno();
	}
}
