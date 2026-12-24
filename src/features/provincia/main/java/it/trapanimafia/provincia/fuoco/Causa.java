package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * How a fire has begun, for who has to find it out afterwards (phase 26 [VF-17]): five numbered cards on the ground, three hypotheses, one of them right. The causes are those of every summer, nearly always nobody's will; when somebody has
 * done it, it is a person nobody names and the papers go to the court. What the cards say is what one sees, and never how it is done. Pure.
 */
public enum Causa {
	/** Lightning; a line of the current in the wind; a hot engine in the dry grass; an outing with its embers; a cigarette end by the road; somebody. */
	FULMINE, CAVO, MOTORE, BRACE, MOZZICONE, QUALCUNO;

	/** The cards that speak for each cause, and those that say nothing, by the end of their keys: {@code reperto.<causa>.<k>}, {@code reperto.niente.<k>}. */
	public static final int PARLANO = 3, NIENTE = 6, CARTELLINI = 5;

	/** Which it was, by the number of a fire: somebody's doing in one case out of eight. */
	public static Causa di(long seed) {
		int k = (int) Math.floorMod(CityHash.mix(seed ^ 0xCA05AL), 16L);
		return k < 2 ? FULMINE : k < 5 ? CAVO : k < 8 ? MOTORE : k < 11 ? BRACE : k < 14 ? MOZZICONE : QUALCUNO;
	}

	/** What the five cards say, as ends of keys: three speak, two do not, in no order. */
	public static List<String> cartellini(long seed) {
		Causa c = di(seed);
		List<String> out = new ArrayList<>();
		for (int k = 0; k < PARLANO; k++) {
			out.add(c.name().toLowerCase(java.util.Locale.ROOT) + "." + k);
		}
		int a = (int) Math.floorMod(CityHash.mix(seed + 11), (long) NIENTE), b = (a + 1 + (int) Math.floorMod(CityHash.mix(seed + 12), NIENTE - 1L)) % NIENTE;
		out.add("niente." + a);
		out.add("niente." + b);
		return mescola(out, seed + 13);
	}

	/** The three hypotheses: the right one and two others. */
	public static List<Causa> ipotesi(long seed) {
		Causa c = di(seed);
		List<Causa> others = new ArrayList<>(List.of(values()));
		others.remove(c);
		List<Causa> out = new ArrayList<>(mescola(others, seed + 21).subList(0, 2));
		out.add(c);
		return mescola(out, seed + 22);
	}

	private static <T> List<T> mescola(List<T> of, long seed) {
		List<T> out = new ArrayList<>(of);
		for (int k = out.size() - 1; k > 0; k--) {
			int j = (int) Math.floorMod(CityHash.mix(seed * 31 + k), k + 1L);
			T t = out.get(k);
			out.set(k, out.get(j));
			out.set(j, t);
		}
		return out;
	}
}
