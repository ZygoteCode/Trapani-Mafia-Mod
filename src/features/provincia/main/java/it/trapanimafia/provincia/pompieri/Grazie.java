package it.trapanimafia.provincia.pompieri;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.provincia.pompieri.Rapporto.Natura;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What people send to who has given a hand (phase 26 [VF-45]): a child's card after the first time, a cake, a letter to the paper, a drawing in its frame, the plaque of the town; never money. Each waits at the board of a station from the
 * day after. Pure.
 *
 * @param aiuti  in how many calls one has given a hand
 * @param attesa what has not been collected yet
 */
public record Grazie(int aiuti, List<Dono> attesa) {
	public enum Tipo {
		BIGLIETTO, TORTA, LETTERA, DISEGNO, TARGA;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** One of them: for what kind of call, from which town, from which day it is there. */
	public record Dono(Tipo tipo, Natura natura, String comune, long dal) {
		static final Codec<Dono> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Tipo::valueOf, Tipo::name).fieldOf("tipo").forGetter(Dono::tipo), Codec.STRING.xmap(Natura::valueOf, Natura::name).fieldOf("natura").forGetter(Dono::natura),
				Codec.STRING.fieldOf("comune").forGetter(Dono::comune), Codec.LONG.fieldOf("dal").forGetter(Dono::dal)).apply(i, Dono::new));
	}

	public static final Grazie NIENTE = new Grazie(0, List.of());
	public static final Codec<Grazie> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("aiuti", 0).forGetter(Grazie::aiuti), Dono.CODEC.listOf().optionalFieldOf("attesa", List.of()).forGetter(Grazie::attesa)).apply(i, Grazie::new));

	/** After which call each comes, and then every so many one of the small ones. */
	private static final int[] QUANDO = {1, 4, 8, 13, 19, 25};
	private static final Tipo[] CHE = {Tipo.BIGLIETTO, Tipo.TORTA, Tipo.LETTERA, Tipo.DISEGNO, Tipo.TORTA, Tipo.TARGA};
	static final int POI = 10;

	/** What comes after the n-th call, or null. */
	public static Tipo dopo(int n) {
		for (int k = 0; k < QUANDO.length; k++) {
			if (QUANDO[k] == n) {
				return CHE[k];
			}
		}
		int more = n - QUANDO[QUANDO.length - 1];
		return more > 0 && more % POI == 0 ? new Tipo[] {Tipo.TORTA, Tipo.BIGLIETTO, Tipo.LETTERA}[more / POI % 3] : null;
	}

	/** One call more. */
	public Grazie aiuta(Caso what, String town, long day) {
		Tipo t = dopo(aiuti + 1);
		if (t == null) {
			return new Grazie(aiuti + 1, attesa);
		}
		List<Dono> all = new ArrayList<>(attesa);
		all.add(new Dono(t, Rapporto.natura(what), town, day + 1));
		return new Grazie(aiuti + 1, List.copyOf(all));
	}

	/** Those that are there on a day. */
	public List<Dono> pronti(long day) {
		return attesa.stream().filter(d -> d.dal() <= day).toList();
	}

	public Grazie prende(Dono d) {
		List<Dono> all = new ArrayList<>(attesa);
		all.remove(d);
		return new Grazie(aiuti, List.copyOf(all));
	}
}
