package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashMap;
import java.util.Map;

/**
 * The notebook of who shoots at paper and at clays (phase 29 [AR-13, AR-14, AR-15]): the best of each, how many sheets, how many races, how many times on the steps; and the notes of who runs the line. Kept with the player. Pure.
 *
 * @param migliori the best by what one shoots with: "pistola_tiro", "carabina_tiro" out of a hundred, "piattelli" out of twenty-five
 * @param note     how many times one has been sent off the line
 */
public record Quaderno(Map<String, Integer> migliori, int fogli, int serie, int gare, int podi, int note, long fuori) {
	public static final Quaderno BIANCO = new Quaderno(Map.of(), 0, 0, 0, 0, 0, -1);
	public static final Codec<Quaderno> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("migliori", Map.of()).forGetter(Quaderno::migliori), Codec.INT.optionalFieldOf("fogli", 0).forGetter(Quaderno::fogli),
			Codec.INT.optionalFieldOf("serie", 0).forGetter(Quaderno::serie), Codec.INT.optionalFieldOf("gare", 0).forGetter(Quaderno::gare), Codec.INT.optionalFieldOf("podi", 0).forGetter(Quaderno::podi), Codec.INT.optionalFieldOf("note", 0).forGetter(Quaderno::note),
			Codec.LONG.optionalFieldOf("fuori", -1L).forGetter(Quaderno::fuori)).apply(i, Quaderno::new));

	public Quaderno {
		migliori = Map.copyOf(migliori);
	}

	private Quaderno con(String what, int points, int sheets, int series) {
		Map<String, Integer> all = new HashMap<>(migliori);
		all.merge(what, points, Math::max);
		return new Quaderno(all, fogli + sheets, serie + series, gare, podi, note, fuori);
	}

	Quaderno foglio(String gun, int points) {
		return con(gun, points, 1, 0);
	}

	Quaderno piattelli(int points) {
		return con("piattelli", points, 0, 1);
	}

	Quaderno gara(boolean podium) {
		return new Quaderno(migliori, fogli, serie, gare + 1, podi + (podium ? 1 : 0), note, fuori);
	}

	/** Sent off the line on a day: until the next one there is no bench for them. */
	Quaderno fuori(long day) {
		return new Quaderno(migliori, fogli, serie, gare, podi, note + 1, day);
	}

	int migliore(String what) {
		return migliori.getOrDefault(what, 0);
	}

	boolean vuoto() {
		return fogli + serie + gare == 0;
	}
}
