package it.trapanimafia.personaggi;

import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;

import static it.trapanimafia.personaggi.Accessorio.*;

/**
 * The habits of the citizens (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 5.3; NC-31): what one wears on the head, holds in the hands and does with them,
 * for the job, the age, the hour and the season. Pure rules: the same person in the same moment always does the same.
 */
public final class Abitudini {
	/**
	 * What somebody is doing.
	 *
	 * @param index   the number of the citizen, for what one has and another has not
	 * @param there   at the place where the activity is done (behind the counter, on the bench), and not on the way
	 * @param weather h hot, m mild, c cold
	 * @param turn    counts the half minutes: a barman does not do the same thing all morning
	 * @param rain    whether it is raining on them
	 */
	public record Momento(Profession job, Activity doing, boolean female, int age, int index, boolean seated, boolean there, char weather, boolean sunday, double hour, long turn,
						  String feast, boolean rain) {
		/** Under a dry sky. */
		public Momento(Profession job, Activity doing, boolean female, int age, int index, boolean seated, boolean there, char weather, boolean sunday, double hour, long turn, String feast) {
			this(job, doing, female, age, index, seated, there, weather, sunday, hour, turn, feast, false);
		}

		/** A day like the others. */
		public Momento(Profession job, Activity doing, boolean female, int age, int index, boolean seated, boolean there, char weather, boolean sunday, double hour, long turn) {
			this(job, doing, female, age, index, seated, there, weather, sunday, hour, turn, "");
		}

		int one(int in) {
			return Math.floorMod(index, in);
		}

		int now(int in) {
			return (int) Math.floorMod(turn + index, (long) in);
		}
	}

	/**
	 * On the head, in the right hand, in the left one; what the hands keep doing, and what they do now and then. Each may be null.
	 *
	 * @param food something to eat in the right hand, by its name among the foods, or null (leftover of the second phase [NC-28])
	 */
	public record Abitudine(Accessorio head, Accessorio hand, Accessorio other, Gesto habit, Gesto act, boolean telephone, String food) {
		public Abitudine(Accessorio head, Accessorio hand, Accessorio other, Gesto habit, Gesto act, boolean telephone) {
			this(head, hand, other, habit, act, telephone, null);
		}

		/** Eats or drinks something, and does something else now and then. */
		private static Abitudine eats(String food, Gesto habit, Gesto act) {
			return new Abitudine(null, null, null, habit, act, false, food);
		}

		private static Abitudine hands(Accessorio hand, Accessorio other, Gesto habit, Gesto act) {
			return new Abitudine(null, hand, other, habit, act, false);
		}

		private static Abitudine keeps(Accessorio hand, Gesto habit) {
			return hands(hand, null, habit, null);
		}

		static Abitudine does(Accessorio hand, Gesto act) {
			return hands(hand, null, null, act);
		}

		private Abitudine with(Accessorio onTheHead) {
			return new Abitudine(onTheHead, hand, other, habit, act, telephone, food);
		}
	}

	private static final Abitudine NOTHING = new Abitudine(null, null, null, null, null, false);

	private Abitudini() {
	}

	public static Abitudine of(Momento m) {
		// the morning of a move: a box in the arms, from the van to the door and back (phase 16)
		if (m.doing() == Activity.TRASLOCO && m.age() >= 12) {
			return Abitudine.keeps(SCATOLA_TRASLOCO, Gesto.PORTA);
		}
		// the water by turns: the jerrycan at the side, by its handle, to the tanker and home (phase 19 [UL-7])
		if (m.doing() == Activity.ACQUA && m.age() >= 12) {
			return Abitudine.keeps(TANICA, null);
		}
		// the round of the postman: the yellow bag at the side (phase 19 [UL-11])
		if (m.doing() == Activity.POSTA && m.age() >= 18) {
			return Abitudine.keeps(BORSA_POSTINO, null);
		}
		// in the rain three in four have their umbrella, always the same one; who works in the open does without (phase 20 [PV-40])
		if (m.rain() && m.age() >= 8 && !m.seated() && m.one(4) != 3 && m.doing() != Activity.CAMPI && m.doing() != Activity.FISHING && !(m.doing() == Activity.WORK && m.there())) {
			return Abitudine.keeps(m.one(8) < 4 ? OMBRELLO_NERO : m.one(8) < 6 ? OMBRELLO_BLU : OMBRELLO_ROSSO, Gesto.CERO).with(head(m));
		}
		Abitudine feast = feast(m);
		if (feast != null) {
			return feast;
		}
		Abitudine hands = m.doing() == Activity.CAMPI && m.age() >= 16 ? field(m) : m.doing() == Activity.WORK || m.doing() == Activity.FISHING ? work(m) : leisure(m);
		return hands.with(fan(m) ? SCIARPA_GRANATA : head(m));
	}

	/** Who goes to see the granata: on Sunday, outside the hot months, from lunch to the evening, one in four between twelve and sixty-five out and about. */
	static boolean fan(Momento m) {
		boolean out = m.doing() == Activity.PASSEGGIATA || m.doing() == Activity.BAR || m.doing() == Activity.VISIT || m.doing() == Activity.MARKET;
		return m.sunday() && m.weather() != 'h' && m.hour() >= 12.5 && m.hour() < 19.5 && out && m.age() >= 12 && m.age() <= 65 && m.one(4) == 0;
	}

	/** The days of the calendar (phase 11): the masks of Carnival, the baskets and the flowers of the Dead, the laurel of who goes round for San Giuseppe. */
	private static Abitudine feast(Momento m) {
		boolean out = m.doing() == Activity.PASSEGGIATA || m.doing() == Activity.VISIT || m.doing() == Activity.FRESCO || m.doing() == Activity.MARKET;
		switch (m.feast() == null ? "" : m.feast()) {
			case "carnevale" -> {
				if (out && m.hour() >= 15 && m.hour() < 20.5 && (m.age() < 14 || m.age() < 30 && m.one(5) == 0)) {
					return Abitudine.does(null, m.now(3) == 0 ? Gesto.RIDE : Gesto.SALUTA).with(MASCHERA);
				}
			}
			case "morti" -> {
				if (m.age() < 12 && out && m.hour() >= 8 && m.hour() < 13) {
					return Abitudine.keeps(CANNISTRU, Gesto.PORTA);
				}
				if (m.age() >= 35 && m.doing() == Activity.VISIT && m.hour() >= 7.5 && m.hour() < 12.5) {
					return Abitudine.keeps(CRISANTEMI, Gesto.PORTA);
				}
			}
			case "san_giuseppe" -> {
				if (m.doing() == Activity.VISIT && m.age() >= 16 && m.hour() >= 9 && m.hour() < 13 && m.one(2) == 0) {
					return Abitudine.keeps(RAMO_ALLORO, Gesto.PORTA);
				}
			}
			default -> {
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ on the head

	private static Accessorio head(Momento m) {
		boolean hot = m.weather() == 'h', cold = m.weather() == 'c';
		if (m.doing() == Activity.CHURCH && m.there()) {
			return null; // one takes the hat off in church
		}
		if (m.doing() == Activity.CAMPI && m.age() >= 16) {
			return hot || m.one(3) != 0 ? CAPPELLO_PAGLIA : cold ? BERRETTO_LANA : COPPOLA;
		}
		if (m.doing() == Activity.WORK || m.doing() == Activity.FISHING) {
			switch (m.job()) {
				case POLIZIOTTO -> {
					return BERRETTO_POLIZIA;
				}
				case CARABINIERE -> {
					return BERRETTO_CARABINIERE;
				}
				case VIGILE -> {
					return BERRETTO_VIGILE;
				}
				case FINANZIERE -> {
					return BERRETTO_FINANZA;
				}
				case GUARDIA_COSTIERA -> {
					return BERRETTO_MARINA;
				}
				case MILITARE -> {
					return m.one(3) == 0 ? FEZ_BERSAGLIERE : BERRETTO_MIMETICO;
				}
				case MURATORE -> {
					return ELMETTO_CANTIERE;
				}
				case OPERAIO, PORTUALE -> {
					return m.one(2) == 0 ? ELMETTO_CANTIERE : CAPPELLINO_BLU;
				}
				case SALINARO -> {
					return CAPPELLO_PAGLIA;
				}
				case PESCATORE -> {
					return hot ? CAPPELLO_PAGLIA : BERRETTO_LANA;
				}
				default -> {
				}
			}
		}
		if (m.doing() == Activity.MARE) {
			return m.age() < 13 ? (m.one(3) == 0 ? CAPPELLINO_ROSSO : null) : m.one(4) == 0 ? CAPPELLO_PAGLIA : null;
		}
		if (m.job() == Profession.TURISTA && !cold) {
			return switch (m.one(6)) {
				case 0, 1 -> CAPPELLO_PAGLIA;
				case 2 -> CAPPELLINO_ROSSO;
				case 3 -> CAPPELLINO_BLU;
				default -> null;
			};
		}
		if (coppola(m.female(), m.age(), m.index())) {
			// the fisherman at rest has his straw hat in summer
			return hot && m.one(9) == 1 ? CAPPELLO_PAGLIA : COPPOLA;
		}
		if (m.age() >= 13 && m.age() < 21 && m.one(7) < 2) {
			return m.one(7) == 0 ? CUFFIE_MUSICA : CAPPELLINO_BLU;
		}
		if (cold && !m.there() && (m.age() < 13 ? m.one(2) == 0 : m.age() < 50 && m.one(7) == 3)) {
			return BERRETTO_LANA;
		}
		return null;
	}

	/** The coppola is for the honest old men (A-01): two men in three from sixty up. */
	public static boolean coppola(boolean female, int age, int index) {
		return !female && age >= 60 && Math.floorMod(index, 3) != 0;
	}

	// ------------------------------------------------------------------ at work

	/** Behind a stall of the market or of a feast: one gives a taste of what is sweet, the others cry their wares and serve. */
	public static Abitudine stall(String goods, Momento m) {
		Abitudine hands = switch (goods) {
			case "calia", "dolciumi" -> Abitudine.does(CONO_CALIA, m.now(3) == 0 ? Gesto.ABBANNIA : Gesto.PORGE);
			case "pesce" -> Abitudine.does(SGOMBRO, m.now(2) == 0 ? Gesto.ABBANNIA : Gesto.MOSTRA);
			default -> Abitudine.does(null, m.now(2) == 0 ? Gesto.ABBANNIA : Gesto.SERVE);
		};
		return hands.with(head(m));
	}

	/** In the fields (phase 20): the hoe on the shoulder on the way, then one digs, one ties the vines, and in September the baskets go to the end of the row. */
	private static Abitudine field(Momento m) {
		if (!m.there()) {
			return Abitudine.keeps(ZAPPA, Gesto.IN_SPALLA);
		}
		double month = it.trapanimafia.world.Colture.month();
		boolean harvest = month >= 8 && month < 10;
		return switch (m.now(4)) {
			case 0 -> harvest ? Abitudine.keeps(CESTA_UVA, Gesto.IN_SPALLA) : Abitudine.keeps(ZAPPA, Gesto.SPALA);
			case 1 -> harvest ? Abitudine.keeps(CESTA_UVA, Gesto.PORTA) : Abitudine.keeps(null, Gesto.RAMMENDA);
			case 2 -> Abitudine.keeps(ZAPPA, Gesto.SPALA);
			default -> Abitudine.does(ZAPPA, Gesto.INDICA);
		};
	}

	private static Abitudine work(Momento m) {
		if (!m.there()) {
			return switch (m.job()) {
				case AVVOCATO, MAGISTRATO -> Abitudine.keeps(BORSA_AVVOCATO, null);
				case MEDICO, INFERMIERE -> Abitudine.keeps(FASCICOLO, null);
				case PESCATORE -> m.doing() == Activity.FISHING ? Abitudine.keeps(RETE_IN_SPALLA, Gesto.IN_SPALLA) : NOTHING;
				case SALINARO -> Abitudine.keeps(CESTO_SALE, Gesto.IN_SPALLA);
				// the round of the bread (phase 16): between seven and eight a baker on the way carries the basket of the morning to the grocer
				case PANETTIERE -> m.hour() >= 7 && m.hour() < 8 ? Abitudine.keeps(CUFINA_PANE, Gesto.PORTA) : NOTHING;
				case GIORNALISTA -> Abitudine.keeps(MACCHINA_FOTOGRAFICA, null);
				default -> NOTHING;
			};
		}
		boolean market = m.hour() >= 7 && m.hour() < 13.5;
		return switch (m.job()) {
			case BARISTA -> switch (m.now(3)) {
				case 0 -> Abitudine.keeps(BICCHIERE, Gesto.ASCIUGA);
				case 1 -> Abitudine.does(PORTAFILTRO, Gesto.BATTE_FILTRO);
				default -> Abitudine.does(TAZZINA, Gesto.SERVE);
			};
			case RISTORATORE -> m.now(2) == 0 ? Abitudine.does(TAZZINA, Gesto.SERVE) : Abitudine.hands(PENNA, TACCUINO, Gesto.SCRIVE, null);
			case PESCIVENDOLO -> Abitudine.does(SGOMBRO, market && m.now(2) == 0 ? Gesto.ABBANNIA : Gesto.MOSTRA);
			case FRUTTIVENDOLO -> Abitudine.does(null, market && m.now(2) == 0 ? Gesto.ABBANNIA : Gesto.SERVE);
			case PASTICCERE -> m.now(3) == 0 ? Abitudine.does(GUANTIERA_DOLCI, Gesto.PORGE) : Abitudine.does(null, Gesto.SERVE);
			case PANETTIERE, MACELLAIO, ALBERGATORE -> Abitudine.does(null, Gesto.SERVE);
			case COMMERCIANTE, TABACCAIO, FARMACISTA -> m.now(3) == 0 ? Abitudine.keeps(null, Gesto.BATTE_A_MACCHINA) : Abitudine.does(null, Gesto.SERVE);
			case IMPIEGATO -> m.one(3) == 0 && m.now(2) == 0 ? Abitudine.hands(TIMBRO, TIMBRO, Gesto.TIMBRA, null) : Abitudine.keeps(null, Gesto.BATTE_A_MACCHINA);
			case AVVOCATO, MAGISTRATO, MEDICO -> m.now(3) == 0 ? Abitudine.keeps(null, Gesto.BATTE_A_MACCHINA) : m.now(3) == 1 ? Abitudine.hands(PENNA, TACCUINO, Gesto.SCRIVE, null) : Abitudine.does(FASCICOLO, Gesto.LEVA_OCCHIALI);
			case INFERMIERE -> Abitudine.hands(PENNA, TACCUINO, Gesto.SCRIVE, null);
			case INSEGNANTE -> m.now(2) == 0 ? Abitudine.keeps(LIBRO, Gesto.LEGGE) : Abitudine.hands(null, null, Gesto.CHIACCHIERA, Gesto.INDICA);
			case GIORNALISTA -> m.now(3) == 0 ? Abitudine.does(MACCHINA_FOTOGRAFICA, Gesto.FOTOGRAFA) : Abitudine.hands(PENNA, TACCUINO, Gesto.SCRIVE, null);
			case POLIZIOTTO, CARABINIERE, FINANZIERE, GUARDIA_COSTIERA -> m.seated() ? Abitudine.keeps(FASCICOLO, Gesto.TAMBURELLA) : Abitudine.keeps(null, Gesto.MANI_DIETRO);
			case MILITARE -> m.seated() ? Abitudine.keeps(FASCICOLO, Gesto.TAMBURELLA) : m.now(3) == 0 ? Abitudine.does(null, Gesto.INDICA) : Abitudine.keeps(null, Gesto.MANI_DIETRO);
			case VIGILE -> m.now(4) == 0 ? Abitudine.hands(PENNA, TACCUINO, Gesto.SCRIVE, null) : m.now(4) == 1 ? Abitudine.does(null, Gesto.FISCHIA) : Abitudine.keeps(null, Gesto.MANI_DIETRO);
			case MURATORE -> m.now(2) == 0 ? Abitudine.keeps(PENNELLO, Gesto.DIPINGE) : Abitudine.keeps(BADILE, Gesto.SPALA);
			case OPERAIO -> Abitudine.keeps(BADILE, Gesto.SPALA);
			case PORTUALE -> Abitudine.does(null, Gesto.INDICA);
			case PESCATORE -> m.now(4) == 0 ? Abitudine.does(null, Gesto.QUANTO_ERA_GRANDE) : Abitudine.keeps(AGO_RETE, Gesto.RAMMENDA);
			case SALINARO -> m.now(3) == 0 ? Abitudine.keeps(CESTO_SALE, Gesto.IN_SPALLA) : Abitudine.keeps(PALA_SALINARO, Gesto.SPALA);
			case PARRUCCHIERE -> Abitudine.keeps(null, Gesto.CHIACCHIERA);
			case PRETE -> m.now(2) == 0 ? Abitudine.keeps(LIBRO, Gesto.LEGGE) : Abitudine.does(null, Gesto.STRETTA_DI_MANO);
			default -> NOTHING;
		};
	}

	// ------------------------------------------------------------------ the rest of the day

	private static Abitudine leisure(Momento m) {
		boolean old = m.age() >= 60, hot = m.weather() == 'h', cold = m.weather() == 'c';
		boolean strolling = m.doing() == Activity.PASSEGGIATA;
		Abitudine bite = bite(m, hot);
		if (bite != null) {
			return bite;
		}
		if (m.age() < 12 || m.doing() == Activity.MARE) {
			return m.age() < 12 && strolling && m.now(4) == 0 ? Abitudine.does(null, Gesto.SALUTA) : NOTHING;
		}
		// the pastries of the Sunday: somebody is always carrying them
		if (m.sunday() && m.hour() >= 10.4 && m.hour() < 13.3 && m.age() >= 18 && m.one(7) == 0 && (strolling || m.doing() == Activity.VISIT || m.doing() == Activity.CHURCH && !m.there())) {
			return Abitudine.keeps(GUANTIERA_DOLCI, Gesto.PORTA);
		}
		if (m.job() == Profession.TURISTA) {
			if (m.one(5) == 4 && !m.seated()) {
				return Abitudine.keeps(CARTINA, Gesto.LEGGE); // the wrong way round: they will ask somebody
			}
			return m.one(2) == 0 ? Abitudine.does(MACCHINA_FOTOGRAFICA, Gesto.FOTOGRAFA) : Abitudine.does(null, Gesto.INDICA);
		}
		if (m.job() == Profession.PRETE) {
			return m.doing() == Activity.CHURCH ? Abitudine.does(null, Gesto.STRETTA_DI_MANO) : Abitudine.keeps(LIBRO, Gesto.LEGGE);
		}
		switch (m.doing()) {
			case CHURCH -> {
				return m.female() && m.age() >= 55 && m.one(3) == 0 && !cold ? Abitudine.keeps(VENTAGLIO, Gesto.SVENTOLA) : NOTHING;
			}
			case MARKET -> {
				return m.one(5) == 0 ? Abitudine.does(PANARU, Gesto.INDICA) : fan(m, cold, Abitudine.does(null, m.now(3) == 0 ? Gesto.MANO_A_CARCIOFO : m.now(3) == 1 ? Gesto.NZU : Gesto.INDICA));
			}
			case VISIT -> {
				return m.one(4) == 0 ? Abitudine.keeps(GUANTIERA_DOLCI, Gesto.PORTA) : fan(m, cold, NOTHING);
			}
			case FRESCO -> {
				if (m.female()) {
					return hot && m.one(2) == 0 ? Abitudine.hands(VENTAGLIO, null, Gesto.SVENTOLA, Gesto.SALUTA) : Abitudine.hands(null, null, m.now(2) == 0 ? Gesto.CHIACCHIERA : Gesto.GINOCCHIA, Gesto.SALUTA);
				}
				return hot && m.one(3) == 0 ? Abitudine.hands(VENTAGLIO_CARTA, null, Gesto.SVENTOLA, Gesto.SALUTA_COPPOLA) : Abitudine.hands(null, null, Gesto.GINOCCHIA, m.now(2) == 0 ? Gesto.SALUTA_COPPOLA : Gesto.NZU);
			}
			case BAR, RESTAURANT -> {
				if (old && !m.female() && m.doing() == Activity.BAR) {
					return m.one(2) == 0 ? Abitudine.keeps(GIORNALE, Gesto.LEGGE) : m.seated() ? Abitudine.hands(null, CARTE_SICILIANE, Gesto.TIENE_CARTE, Gesto.GIOCA_CARTA) : Abitudine.does(null, Gesto.SALUTA_COPPOLA);
				}
				return m.seated() ? Abitudine.hands(null, null, m.now(2) == 0 ? Gesto.CHIACCHIERA : Gesto.GINOCCHIA, Gesto.RIDE) : Abitudine.does(null, small(m));
			}
			case PASSEGGIATA -> {
				if (!old) {
					return m.age() < 30 && m.one(3) == 0 ? new Abitudine(null, null, null, Gesto.TELEFONO, null, true) : Abitudine.does(null, small(m));
				}
				if (m.female()) {
					return fan(m, cold, Abitudine.does(null, small(m)));
				}
				if (m.one(4) == 0) {
					return Abitudine.keeps(GIORNALE, Gesto.LEGGE);
				}
				Gesto tale = m.one(7) == 3 ? Gesto.QUANTO_ERA_GRANDE : m.now(3) == 0 ? Gesto.NZU : Gesto.SALUTA_COPPOLA;
				return m.age() >= 74 && m.one(4) == 1 ? Abitudine.does(BASTONE, tale) : Abitudine.hands(null, null, m.seated() ? Gesto.GINOCCHIA : Gesto.MANI_DIETRO, tale);
			}
			default -> {
				return NOTHING;
			}
		}
	}

	/** At the table one eats, at the counter one drinks one's coffee, and on the Corso of a summer evening somebody always has an ice cream; null for who is doing none of that now. */
	private static Abitudine bite(Momento m, boolean hot) {
		boolean strolling = m.doing() == Activity.PASSEGGIATA, bar = m.doing() == Activity.BAR && m.there(), child = m.age() < 12;
		if (m.age() < 3) {
			return null;
		}
		if ((m.doing() == Activity.RESTAURANT || m.doing() == Activity.LUNCH) && m.seated()) {
			return m.now(4) == 0 && !child ? Abitudine.keeps(BICCHIERE, Gesto.BEVE) : m.now(4) == 1 ? null : Abitudine.keeps(null, Gesto.MANGIA);
		}
		if (bar && m.hour() >= 6 && m.hour() < 11 && m.now(3) != 0) {
			return m.one(3) == 0 ? Abitudine.eats("cornetto", Gesto.MANGIA, null) : child ? null : Abitudine.keeps(TAZZINA, Gesto.BEVE);
		}
		if (bar && m.hour() >= 12 && m.hour() < 15 && m.one(3) != 2) {
			return m.now(3) == 0 ? null : m.one(3) == 0 ? Abitudine.eats("arancina", Gesto.MANGIA, null) : Abitudine.eats("pane_cunzato", Gesto.MANGIA, null);
		}
		if (bar && hot && m.hour() >= 15 && m.one(2) == 0) {
			return m.now(3) == 0 ? null : m.one(4) < 2 ? Abitudine.keeps(CONO_GELATO, Gesto.MANGIA) : Abitudine.eats("granita_limone", Gesto.BEVE, null);
		}
		if (strolling && hot && m.hour() >= 16.5 && m.hour() < 24 && (child ? m.now(3) == 0 : m.now(9) == 0)) {
			return Abitudine.keeps(CONO_GELATO, Gesto.MANGIA);
		}
		if (strolling && !hot && m.feast() != null && !m.feast().isEmpty() && m.hour() >= 16 && m.now(9) == 0) {
			return Abitudine.keeps(CONO_CALIA, Gesto.MANGIA); // calia e simenza: there is no feast without
		}
		return strolling && m.sunday() && m.hour() >= 11 && m.hour() < 13.5 && m.now(12) == 0 ? Abitudine.eats("cannolo", Gesto.MANGIA, null) : null;
	}

	private static Abitudine fan(Momento m, boolean cold, Abitudine otherwise) {
		return m.female() && m.age() >= 55 && m.one(3) == 0 && !cold ? Abitudine.hands(VENTAGLIO, null, Gesto.SVENTOLA, otherwise.act()) : otherwise;
	}

	/** Small gestures of whoever stands about with somebody. */
	private static Gesto small(Momento m) {
		return switch (m.now(6)) {
			case 0 -> Gesto.MANO_A_CARCIOFO;
			case 1 -> Gesto.RIDE;
			case 2 -> Gesto.NZU;
			case 3 -> Gesto.INDICA;
			case 4 -> Gesto.GUARDA_OROLOGIO;
			default -> null;
		};
	}
}
