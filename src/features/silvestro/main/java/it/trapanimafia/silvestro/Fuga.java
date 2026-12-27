package it.trapanimafia.silvestro;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * A dog that has run away (phase 31 [CB-33]): whose it is, where they live, where it hides. It always comes home: with somebody, or by itself after two days. Pure.
 *
 * @param casa whether it is home again
 */
record Fuga(long anno, int numero, String padrone, int nome, int manto, int doorX, int doorZ, int x, int z, boolean casa) {
	static final Codec<Fuga> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("anno").forGetter(Fuga::anno), Codec.INT.fieldOf("numero").forGetter(Fuga::numero), Codec.STRING.fieldOf("padrone").forGetter(Fuga::padrone),
			Codec.INT.fieldOf("nome").forGetter(Fuga::nome), Codec.INT.fieldOf("manto").forGetter(Fuga::manto), Codec.INT.fieldOf("door_x").forGetter(Fuga::doorX), Codec.INT.fieldOf("door_z").forGetter(Fuga::doorZ),
			Codec.INT.fieldOf("x").forGetter(Fuga::x), Codec.INT.fieldOf("z").forGetter(Fuga::z), Codec.BOOL.optionalFieldOf("casa", false).forGetter(Fuga::casa)).apply(i, Fuga::new));
	/** So many in one night at most: nobody can look for ten. */
	static final int AL_MASSIMO = 2, NOMI = 20, MANTI = 3;

	Fuga tornato() {
		return new Fuga(anno, numero, padrone, nome, manto, doorX, doorZ, x, z, true);
	}

	/** Those of one end of the year. */
	static List<Fuga> di(List<Fuga> all, long year) {
		return all.stream().filter(f -> f.anno == year).toList();
	}

	/** The list with one more of this year, or with one that has changed; those of the years before are let go. */
	static List<Fuga> con(List<Fuga> all, Fuga one) {
		List<Fuga> out = new ArrayList<>(all.stream().filter(f -> f.anno == one.anno && f.numero != one.numero).toList());
		out.add(one);
		return List.copyOf(out);
	}
}
