package it.trapanimafia.events.processioni;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.provincia.Comuni;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The processions of the year, each with its day, its hours and who goes out. The hours of Holy Week are the official ones of 2025 and 2026; the
 * painting of the porters spends the night in a chapel in Piazza Lucatelli and goes back the evening after, when the one of the people has met it.
 * <p>
 * Besides those of the city there is one for each of the other towns, on the day of its patron (phase 20 [PV-25]): {@link #paesi}.
 */
public final class Rito {
	private static final List<Rito> CITTA = new ArrayList<>();

	public static final Rito MASSARI = new Rito("MASSARI", HolyWeek.Phase.TUESDAY, -1, new Orario(16, 22, 46.5, 48.5, 0), true, 34, Gruppo.MASSARI);
	public static final Rito POPOLO = new Rito("POPOLO", HolyWeek.Phase.WEDNESDAY, -1, new Orario(14.5, 18.4, 19, 22.5, 0), true, 34, Gruppo.POPOLO);
	/** Out at two on Good Friday, a rest in Piazza Vittorio Emanuele until one in the night, back from half past eight in the morning. */
	public static final Rito MISTERI = new Rito("MISTERI", HolyWeek.Phase.GOOD_FRIDAY, -1, new Orario(14, 20, 25, 32.5, 0.11), true, 66, Gruppo.MISTERI.toArray(Gruppo[]::new));
	public static final Rito RISORTO = new Rito("RISORTO", HolyWeek.Phase.EASTER, -1, Orario.straight(9.2, 11), true, 22, Gruppo.RISORTO);
	public static final Rito PAOLA = new Rito("PAOLA", null, CityCalendar.SANTU_PATRI_DAY, new Orario(16, 18.7, 19.5, 22, 0), false, 44, Gruppo.PAOLA);
	public static final Rito ALBERTO = new Rito("ALBERTO", null, CityCalendar.SANT_ALBERTO_DAY, Orario.straight(18.5, 23), false, 26, Gruppo.ALBERTO);
	public static final Rito MADONNA = new Rito("MADONNA", null, CityCalendar.FESTA_DAY, Orario.straight(20.75, 23.9), false, 52, Gruppo.MADONNA);

	private final String name;
	private final int number;
	private final HolyWeek.Phase phase;
	private final int cycle, crowd;
	public final Orario orario;
	/** It leaves from the church where the groups are kept that year, which is a choice of the server. */
	private final boolean fromTheChurch;
	public final List<Gruppo> gruppi;
	/** The town it goes through; null for those of the city. */
	public final Comuni.Profilo paese;

	private Rito(String name, HolyWeek.Phase phase, int cycle, Orario orario, boolean fromTheChurch, int crowd, Gruppo... gruppi) {
		this.name = name;
		this.phase = phase;
		this.cycle = cycle;
		this.orario = orario;
		this.fromTheChurch = fromTheChurch;
		this.crowd = crowd;
		this.gruppi = List.of(gruppi);
		paese = null;
		number = CITTA.size();
		CITTA.add(this);
	}

	private Rito(Comuni.Profilo town, int number) {
		name = "PATRONO_" + town.id().toUpperCase(Locale.ROOT);
		phase = null;
		cycle = town.patrono().ciclo();
		// in the warm months at dusk, in winter in the afternoon
		boolean summer = cycle >= 9 && cycle <= 19;
		orario = summer ? Orario.straight(19, 22.6) : Orario.straight(16.5, 19.8);
		fromTheChurch = false;
		crowd = 46;
		gruppi = List.of(vara(town.patrono().nome()));
		paese = town;
		this.number = number;
	}

	/** Those of a town that are not of its patron: today the Misteri of Erice. */
	private Rito(Comuni.Profilo town, String name, HolyWeek.Phase phase, Orario orario, int crowd, Gruppo... gruppi) {
		this.name = name;
		this.phase = phase;
		cycle = -1;
		this.orario = orario;
		fromTheChurch = false;
		this.crowd = crowd;
		this.gruppi = List.of(gruppi);
		paese = town;
		number = 99;
	}

	/** What stands on the vara of a patron, by its name. */
	static Gruppo vara(String patron) {
		return patron.startsWith("Madonna") || patron.startsWith("Maria") ? Gruppo.MARIA : patron.contains("Crocifisso") ? Gruppo.CROCIFISSO : patron.startsWith("Santa ") ? Gruppo.SANTA : Gruppo.SANTO;
	}

	private static volatile List<Rito> paesi;

	/** Those of the towns that have a way written for it. */
	public static List<Rito> paesi() {
		List<Rito> known = paesi;
		if (known == null) {
			List<Rito> out = new ArrayList<>();
			for (Comuni.Profilo c : Comuni.all()) {
				if (!c.id().equals("trapani") && Percorso.haPaese(c.id())) {
					out.add(new Rito(c, 100 + out.size()));
				}
			}
			paesi = known = List.copyOf(out);
		}
		return known;
	}

	private static volatile List<Rito> tutti;

	/**
	 * Every one of the towns: those of the patrons and, on Good Friday, the Misteri of Erice, that go out of San Giuliano at two and are back in the evening:
	 * six groups on the shoulders, up and down the cobbles, in silence (phase 12 [AE 5]).
	 */
	public static List<Rito> deiPaesi() {
		List<Rito> known = tutti;
		if (known == null) {
			List<Rito> out = new ArrayList<>(paesi());
			if (Percorso.haPaese("misteri_erice")) {
				out.add(new Rito(Comuni.of("erice"), "MISTERI_ERICE", HolyWeek.Phase.GOOD_FRIDAY, Orario.straight(14, 22.3), 58,
						Gruppo.ORTO, Gruppo.FLAGELLAZIONE, Gruppo.SPINE, Gruppo.CALVARIO, Gruppo.URNA, Gruppo.ADDOLORATA));
			}
			tutti = known = List.copyOf(out);
		}
		return known;
	}

	/** Whether it is the one of the patron of a town. */
	public boolean patronale() {
		return paese != null && phase == null;
	}

	/** That of a town, or null. */
	public static Rito paese(String comune) {
		return paesi().stream().filter(r -> r.paese.id().equals(comune)).findFirst().orElse(null);
	}

	/** Those of the city, in the order of the year. */
	public static List<Rito> values() {
		return List.copyOf(CITTA);
	}

	public static Rito valueOf(String name) {
		return CITTA.stream().filter(r -> r.name.equals(name)).findFirst().orElseThrow(() -> new IllegalArgumentException(name));
	}

	public int ordinal() {
		return number;
	}

	@Override
	public String toString() {
		return name;
	}

	/** How its texts begin: the patrons of the towns share theirs. */
	public String key() {
		return patronale() ? "patrono" : name.toLowerCase(Locale.ROOT);
	}

	/** Whether it leaves on a day. */
	public boolean on(long day) {
		return day >= 1 && (phase != null ? HolyWeek.of(day) == phase : CityCalendar.cycleDay(day) == cycle);
	}

	/** Whether the groups are at the Collegio this year, as in 2026, and not at the Purgatorio. */
	public static boolean collegio() {
		return "collegio".equalsIgnoreCase(TrapaniConfig.get().events.misteriChurch);
	}

	/** The name of its itinerary. */
	public String itinerary() {
		return paese != null ? Percorso.PAESE + (patronale() ? paese.id() : key()) : !fromTheChurch ? key() : key() + (collegio() ? "_collegio" : "_purgatorio");
	}

	public boolean mourning() {
		return gruppi.getFirst().mourning();
	}

	/** Of a hundred people of the old town, how many go and see it. */
	public int crowd() {
		return crowd;
	}
}
