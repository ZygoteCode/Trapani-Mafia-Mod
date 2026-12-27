package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * An evening on foot with who goes round to listen (phase 30 [DD-31]): four people, each with something they need and do not ask for. In the bag there is water, a blanket, a telephone, a card with an address; and there is one's time. One may
 * get it wrong: they say so, and one tries again. Pure.
 */
final class Uscita {
	/** What somebody needs: what is in the bag, one's time, an ambulance. */
	enum Bisogno {
		ACQUA, COPERTA, ASCOLTO, CASA, SERVIZIO, SOCCORSO;

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Who one may meet, by what they need; for some of them another thing does as well. */
	private static final Bisogno[] SERVE = {Bisogno.ACQUA, Bisogno.COPERTA, Bisogno.ASCOLTO, Bisogno.CASA, Bisogno.SERVIZIO, Bisogno.SOCCORSO, Bisogno.ASCOLTO, Bisogno.ACQUA, Bisogno.SERVIZIO, Bisogno.CASA};
	private static final Bisogno[] ANCHE = {null, null, null, null, null, null, Bisogno.SERVIZIO, null, Bisogno.ASCOLTO, Bisogno.ASCOLTO};
	static final int INCONTRI = SERVE.length, SERA = 4;

	private Uscita() {
	}

	static Bisogno serve(int meeting) {
		return SERVE[meeting];
	}

	/** Whether they are sitting when one comes by: one waits for the first bus, one does not get up. */
	static boolean siede(int meeting) {
		return meeting == 1 || meeting == 2;
	}

	static boolean basta(int meeting, Bisogno what) {
		return SERVE[meeting] == what || ANCHE[meeting] == what;
	}

	/** The four of an evening, in their order: no two alike in what they need, somebody who only wants to talk always, an ambulance not every time and never first. */
	static List<Integer> stasera(long day) {
		long h = CityHash.mix(day * 0x2545F4914F6CDD1DL);
		List<Integer> all = new ArrayList<>();
		for (int k = 0; k < INCONTRI; k++) {
			all.add(k);
		}
		all.sort(java.util.Comparator.comparingLong(k -> CityHash.mix(h ^ k * 0x9E3779B97F4A7C15L)));
		List<Integer> out = new ArrayList<>();
		out.add(all.stream().filter(k -> SERVE[k] == Bisogno.ASCOLTO).findFirst().orElseThrow());
		boolean crew = Math.floorMod(h >>> 24, 3L) == 0;
		if (crew) {
			out.add(all.stream().filter(k -> SERVE[k] == Bisogno.SOCCORSO).findFirst().orElseThrow());
		}
		for (int k : all) {
			if (out.size() < SERA && SERVE[k] != Bisogno.SOCCORSO && out.stream().noneMatch(o -> SERVE[o] == SERVE[k])) {
				out.add(k);
			}
		}
		out.sort(java.util.Comparator.comparingInt((Integer k) -> SERVE[k] == Bisogno.SOCCORSO ? 1 : 0).thenComparingLong(k -> CityHash.mix(h ^ k * 0x51L)));
		if (crew) { // the last but one: afterwards one goes on, with somebody who wants to talk or go home
			out.add(2, out.removeLast());
		}
		return List.copyOf(out);
	}

	/**
	 * What one has done so far, kept with them.
	 *
	 * @param volte how many evenings, {@code persone} how many people, {@code ultima} the last day
	 */
	record Diario(int volte, int persone, long ultima) {
		static final Diario MAI = new Diario(0, 0, Long.MIN_VALUE / 2);
		static final Codec<Diario> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("volte", 0).forGetter(Diario::volte), Codec.INT.optionalFieldOf("persone", 0).forGetter(Diario::persone),
				Codec.LONG.optionalFieldOf("ultima", Long.MIN_VALUE / 2).forGetter(Diario::ultima)).apply(i, Diario::new));

		Diario torna(long day, int people) {
			return new Diario(volte + 1, persone + people, day);
		}
	}
}
