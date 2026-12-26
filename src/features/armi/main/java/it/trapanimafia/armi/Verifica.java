package it.trapanimafia.armi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * What a volunteer warden has in their hands when somebody shows them their papers (phase 29 [AR-29]): a licence, a policy, a card with its crosses, a bag, a distance from the nearest house. In most cases everything is in order; now and then one
 * thing is not, and only one. Pure.
 */
final class Verifica {
	enum Esito {
		IN_REGOLA, LICENZA, ASSICURAZIONE, SEGNO, SETTIMANA, CARNIERE, SPECIE, POSTO;

		String key() {
			return "trapani_mafia.armi.verifica." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/**
	 * Somebody's papers.
	 *
	 * @param licenza   the last day the licence is good for, {@code polizza} the last day of the policy
	 * @param segnata   whether there is a cross for today, {@code settimana} how many there are this week, with it
	 * @param capi      what is in the bag, by species
	 * @param case_     how many steps from the nearest house, {@code strada} from the nearest road
	 */
	record Cacciatore(long licenza, long polizza, boolean segnata, int settimana, Map<String, Integer> capi, int case_, int strada, Esito giusto) {
	}

	private Verifica() {
	}

	/** Everything that is wrong with somebody on a day: nothing, or one thing, for those that {@link #caso} makes. */
	static Set<Esito> sbagli(Cacciatore c, String district, long day) {
		Set<Esito> out = EnumSet.noneOf(Esito.class);
		if (c.licenza < day) {
			out.add(Esito.LICENZA);
		}
		if (c.polizza < day) {
			out.add(Esito.ASSICURAZIONE);
		}
		if (!c.segnata) {
			out.add(Esito.SEGNO);
		}
		if (c.settimana > Calendario.A_SETTIMANA) {
			out.add(Esito.SETTIMANA);
		}
		int all = 0;
		for (Map.Entry<String, Integer> e : c.capi.entrySet()) {
			Calendario.Apertura a = Calendario.di(e.getKey(), district);
			if (a == null || !a.dentro(CityCalendar.cycleDay(day))) {
				out.add(Esito.SPECIE);
			} else if (e.getValue() > a.giorno()) {
				out.add(Esito.CARNIERE);
			}
			all += e.getValue();
		}
		if (all > Calendario.CAPI) {
			out.add(Esito.CARNIERE);
		}
		if (c.case_ < Calendario.CASE || c.strada < Calendario.STRADE) {
			out.add(Esito.POSTO);
		}
		return out;
	}

	/** Somebody one meets on a day that is open: always the same for the same seed. */
	static Cacciatore caso(long seed, String district, long day) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(seed ^ day * 0x29A29L));
		Esito wrong = rng.nextInt(5) < 2 ? Esito.IN_REGOLA : Esito.values()[1 + rng.nextInt(Esito.values().length - 1)];
		int c = CityCalendar.cycleDay(day);
		List<String> open = new ArrayList<>(Calendario.specie().stream().filter(s -> Fauna.di(s).stato() == Fauna.Stato.CACCIABILE && Calendario.di(s, district).dentro(c)).toList());
		Map<String, Integer> bag = new LinkedHashMap<>();
		int kinds = Math.min(open.size(), rng.nextInt(3));
		for (int k = 0; k < kinds; k++) {
			String s = open.remove(rng.nextInt(open.size()));
			bag.put(s, 1 + rng.nextInt(Math.min(4, Calendario.di(s, district).giorno())));
		}
		if (wrong == Esito.CARNIERE) { // of something one may take only a few of: one too many
			String few = Calendario.specie().stream().filter(s -> Fauna.di(s).stato() == Fauna.Stato.CACCIABILE && Calendario.di(s, district).dentro(c) && Calendario.di(s, district).giorno() <= 5).findFirst().orElse(null);
			if (few == null) {
				wrong = Esito.SEGNO;
			} else {
				bag.clear();
				bag.put(few, Calendario.di(few, district).giorno() + 1 + rng.nextInt(2));
			}
		} else if (wrong == Esito.SPECIE) {
			List<String> never = Fauna.tutte().stream().filter(s -> s.uccello() && s.stato() == Fauna.Stato.TUTELATA && s.vita() != Fauna.Vita.CIELO && s.vita() != Fauna.Vita.ALTROVE).map(Fauna.Specie::id).toList();
			bag.put(never.get(rng.nextInt(never.size())), 1);
		}
		int week = 1 + rng.nextInt(Calendario.A_SETTIMANA);
		boolean house = wrong == Esito.POSTO && rng.nextBoolean();
		return new Cacciatore(wrong == Esito.LICENZA ? day - 1 - rng.nextInt(40) : day + 3 + rng.nextInt(120), wrong == Esito.ASSICURAZIONE ? day - 1 - rng.nextInt(12) : day + rng.nextInt(26), wrong != Esito.SEGNO,
				wrong == Esito.SETTIMANA ? Calendario.A_SETTIMANA + 1 : week, java.util.Collections.unmodifiableMap(bag), house ? 30 + rng.nextInt(62) : 104 + rng.nextInt(400), wrong == Esito.POSTO && !house ? 8 + rng.nextInt(38) : 54 + rng.nextInt(300), wrong);
	}
}
