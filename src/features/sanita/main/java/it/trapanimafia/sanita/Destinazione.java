package it.trapanimafia.sanita;

import it.trapanimafia.world.gen.CityHash;

import java.util.Comparator;
import java.util.List;

/**
 * Where somebody is taken (phase 27 [OS-6]): to the nearest hospital that has what is needed, and to the next one when that ward is shut for works on that day; the gravest accidents are steadied here and go on to the great hospital of
 * Palermo. The one who is taken knows it before they set off. Pure.
 */
public final class Destinazione {
	/**
	 * @param verso    the hospital
	 * @param ripiego  the one it would have been, when its ward is shut today; null otherwise
	 * @param palermo  whether one goes on to Palermo from there, once steadied
	 */
	public record Scelta(Presidio verso, Presidio ripiego, boolean palermo) {
	}

	/** Out of so many days a ward is shut for works for two; never the emergency department itself. */
	private static final int GIRO = 23, LAVORI = 2;

	private Destinazione() {
	}

	/** Whether a ward of a hospital takes nobody on a day: the air conditioning, the painters. The emergencies go to the next one. */
	public static boolean fermo(Presidio p, String rete, long day) {
		if (rete.equals("generale")) {
			return false;
		}
		long shift = CityHash.mix(p.id().hashCode() * 31L + rete.hashCode());
		return Math.floorMod(day + Math.floorMod(shift, GIRO), GIRO) < LAVORI;
	}

	/** Where somebody goes from a place on a day; from the islands {@code isola} is where the helicopter or the boat take them. */
	public static Scelta scegli(Condizione c, double x, double z, long day) {
		return scegli(c.rete(), c.livello(), x, z, day);
	}

	/** Where whoever goes there on their own feet is sent: with nothing in particular to the nearest, otherwise where that can be looked after. */
	static Presidio da_solo(Condizione c, double x, double z, long day) {
		return c == null ? Presidio.vicino(x, z, "generale") : scegli(c, x, z, day).verso();
	}

	static Scelta scegli(String rete, int livello, double x, double z, long day) {
		Presidio island = Presidio.tutti().stream().filter(p -> p.isola() && p.km(x, z) < 20).findFirst().orElse(null);
		if (island != null && island.reti().contains(rete)) {
			return new Scelta(island, null, false);
		}
		// whoever is in danger does not stop at a territorial post
		List<Presidio> able = Presidio.tutti().stream().filter(p -> !p.isola() && (livello > 2 || !p.pte())).sorted(Comparator.comparingDouble(p -> p.km(x, z))).toList(), fit = able.stream().filter(p -> p.reti().contains(rete)).toList();
		if (fit.isEmpty()) {
			fit = able;
		}
		Presidio first = fit.getFirst(), open = fit.stream().filter(p -> !fermo(p, rete, day)).findFirst().orElse(first);
		// what cannot be looked after to the end in the province goes on to Palermo: the gravest accident, one time out of three
		boolean on = rete.equals("trauma") && livello == 1 && Math.floorMod(CityHash.mix(day * 7919L + (long) x * 31 + (long) z), 3) == 0;
		return new Scelta(open, open == first ? null : first, on);
	}
}
