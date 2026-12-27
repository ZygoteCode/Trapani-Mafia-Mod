package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A sheet to be written together (phase 32 [AD-61]): five sentences on the table, three go on it. Those that say what somebody has really done are worth something; that a cousin sends them, nothing. Pure. */
final class Curriculum {
	/** How many sentences there are of each sort. */
	static final int BUONE = 6, VUOTE = 6, SCELTE = 3;
	final long seme;
	private final Set<String> messe = new LinkedHashSet<>();

	Curriculum(long seme) {
		this.seme = seme;
	}

	/** The five on the table: {@code b0…} the good ones, {@code v0…} the others. */
	List<String> frasi() {
		List<String> out = new ArrayList<>();
		int from = (int) Math.floorMod(CityHash.mix(seme), (long) BUONE), other = (int) Math.floorMod(CityHash.mix(seme + 5), (long) VUOTE);
		for (int k = 0; k < SCELTE; k++) {
			out.add("b" + (from + k * 5) % BUONE);
		}
		out.add((int) Math.floorMod(CityHash.mix(seme + 9), 4L), "v" + other);
		out.add((int) Math.floorMod(CityHash.mix(seme + 13), 5L), "v" + (other + 1 + (int) Math.floorMod(CityHash.mix(seme + 17), VUOTE - 1L)) % VUOTE);
		return out;
	}

	/** One goes on the sheet, or comes off it. */
	void tocca(String which) {
		if (!messe.remove(which) && messe.size() < SCELTE && frasi().contains(which)) {
			messe.add(which);
		}
	}

	boolean messa(String which) {
		return messe.contains(which);
	}

	boolean pieno() {
		return messe.size() == SCELTE;
	}

	int buone() {
		return (int) messe.stream().filter(m -> m.startsWith("b")).count();
	}

	/** Whether somebody calls back: surely with three good ones, half the times with two. */
	boolean chiamano() {
		return buone() == SCELTE || buone() == SCELTE - 1 && Math.floorMod(CityHash.mix(seme + 23), 2L) == 0;
	}
}
