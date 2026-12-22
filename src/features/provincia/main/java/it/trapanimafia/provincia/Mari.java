package it.trapanimafia.provincia;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Tempo;

import java.util.List;
import java.util.SplittableRandom;

/**
 * The runs over the sea of the ports of the province (phase 20 [PV-9]) and the islands that depend on them [PV-36]: from where, to where, in how long, in which
 * months, with which wind they stay in the harbour. When they stay, the shops of the island live on what they have: after a day no fresh bread and no paper, after three
 * the shelves are empty, and the boat that comes back is met by half of the village. Timetables of the game. Pure.
 */
public final class Mari {
	/** How rough it may be before a run is called off: no matter which wind, not with the maestrale, only when it is calm. */
	public enum Tenuta {
		FORTE, MEDIA, POCA
	}

	/**
	 * A run over the sea.
	 *
	 * @param porto  the comune it leaves from, and {@code meta} the one it goes to
	 * @param mezzo  hydrofoil, ferry, or a boat for trips
	 * @param estate only in summer
	 */
	public record Corsa(String id, String porto, String meta, String mezzo, int minuti, int corse, boolean estate, Tenuta tenuta) {
	}

	public static final List<Corsa> CORSE = List.of(
			new Corsa("egadi", "trapani", "favignana", "hydrofoil", 35, 7, false, Tenuta.MEDIA),
			new Corsa("marsala_favignana", "marsala", "favignana", "hydrofoil", 30, 3, false, Tenuta.MEDIA),
			new Corsa("pantelleria", "trapani", "pantelleria", "ferry", 450, 1, false, Tenuta.FORTE),
			new Corsa("mazara_pantelleria", "mazara_del_vallo", "pantelleria", "hydrofoil", 150, 1, true, Tenuta.POCA),
			new Corsa("zingaro", "castellammare_del_golfo", "san_vito_lo_capo", "boat", 180, 2, true, Tenuta.POCA),
			new Corsa("san_vito_egadi", "san_vito_lo_capo", "favignana", "boat", 95, 1, true, Tenuta.POCA));
	/** The islands, how many days their shops hold out, and which run feeds them. */
	private static final java.util.Map<String, String> ISOLE = java.util.Map.of("favignana", "egadi", "pantelleria", "pantelleria");
	static final int PIENO = 6;

	private Mari() {
	}

	/** What a run does on a day: it goes, or why it does not. */
	public enum Esito {
		PARTE, MARE_GROSSO, FUORI_STAGIONE
	}

	public static Esito oggi(Corsa c, long day) {
		Tempo.Giorno w = Tempo.di(day);
		if (c.estate() && Tempo.stagione(day) != Tempo.Stagione.ESTATE) {
			return Esito.FUORI_STAGIONE;
		}
		boolean stays = switch (c.tenuta()) {
			// the big ferry stays only when it really storms: one maestrale in three
			case FORTE -> w.vento() == CityWeather.Wind.MAESTRALE && new SplittableRandom(day * 0x94D049BB133111EBL ^ 0x3A2EL).nextInt(3) == 0;
			case MEDIA -> w.vento() == CityWeather.Wind.MAESTRALE;
			case POCA -> w.vento() != CityWeather.Wind.CALMO || w.pioggia() > 8;
		};
		return stays ? Esito.MARE_GROSSO : Esito.PARTE;
	}

	public static Corsa of(String id) {
		return CORSE.stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow();
	}

	/** A day more on the islands: the boat came, or they live on what there is. */
	static void avanza(StatoProvincia s, long day) {
		for (String island : ISOLE.keySet().stream().sorted().toList()) {
			int had = s.scorte.getOrDefault(island, PIENO);
			boolean came = oggi(of(ISOLE.get(island)), day) == Esito.PARTE;
			int now = came ? PIENO : Math.max(0, had - 2);
			s.scorte.put(island, now);
			if (now <= PIENO - 4) {
				s.pane.put(island, day);
			}
			if (came && had <= PIENO - 4) {
				s.fatto(day, island, "isola_rifornita");
			} else if (!came && now <= PIENO - 4 && had > PIENO - 4) {
				s.fatto(day, island, "isola_senza_pane");
			} else if (!came && now == 0 && had > 0) {
				s.fatto(day, island, "isola_scaffali");
			}
		}
	}

	/** The days the shops of an island still have goods for; the full store for the mainland. */
	public static int scorte(StatoProvincia s, String comune) {
		return s.scorte.getOrDefault(comune, PIENO);
	}
}
