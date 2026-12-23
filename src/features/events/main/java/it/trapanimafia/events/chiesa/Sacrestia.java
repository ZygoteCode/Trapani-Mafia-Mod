package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.guide.Messe;
import it.trapanimafia.world.guide.Messe.Comunita;

import java.util.ArrayList;
import java.util.List;

/**
 * A day as the sexton of a parish (phase 23 [CC-6]): to open, to sweep the churchyard, to bring flowers, to ring before a mass, to close in the evening. Little money, as it is; nothing sacred is touched.
 * Pure.
 *
 * @param fatti what is done; {@code foglie} how many heaps have been swept
 */
public record Sacrestia(long parrocchia, long giorno, List<String> fatti, int foglie) {
	public static final Codec<Sacrestia> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("parrocchia").forGetter(Sacrestia::parrocchia), Codec.LONG.fieldOf("giorno").forGetter(Sacrestia::giorno),
			Codec.STRING.listOf().fieldOf("fatti").forGetter(Sacrestia::fatti), Codec.INT.optionalFieldOf("foglie", 0).forGetter(Sacrestia::foglie)).apply(i, Sacrestia::new));

	public enum Compito {
		APRIRE(6.5, 9), SPAZZARE(7, 19), FIORI(8, 18), CAMPANE(7, 20), CHIUDERE(19.5, 23);

		public final double dalle, alle;

		Compito(double dalle, double alle) {
			this.dalle = dalle;
			this.alle = alle;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** How many heaps of leaves there are in a churchyard in the morning; what each thing done is thanked with, in cents. */
	public static final int MUCCHI = 3;
	public static final long COMPENSO = 600;
	/** How long before a mass one rings, in hours. */
	private static final double PRIMA = 0.45;

	public static Sacrestia nuova(long parish, long day) {
		return new Sacrestia(parish, day, List.of(), 0);
	}

	public boolean fatto(Compito c) {
		return fatti.contains(c.key());
	}

	/** Whether a thing can be done at an hour: the bells only before a mass of the day. */
	public boolean ora(Compito c, double hour) {
		if (fatto(c) || hour < c.dalle || hour >= c.alle) {
			return false;
		}
		if (c != Compito.CAMPANE) {
			return true;
		}
		double next = Messe.prossima(Comunita.PARROCCHIA, parrocchia, giorno, hour);
		return next > 0 && next - hour <= PRIMA;
	}

	public Sacrestia con(Compito c) {
		if (fatto(c)) {
			return this;
		}
		List<String> more = new ArrayList<>(fatti);
		more.add(c.key());
		return new Sacrestia(parrocchia, giorno, List.copyOf(more), foglie);
	}

	/** A heap has been swept away; with the last one the churchyard is clean. */
	public Sacrestia spazza() {
		Sacrestia next = new Sacrestia(parrocchia, giorno, fatti, foglie + 1);
		return next.foglie >= MUCCHI ? next.con(Compito.SPAZZARE) : next;
	}

	/** What one is given when the day is over. */
	public long compenso() {
		return fatti.size() * COMPENSO + (fatti.size() == Compito.values().length ? 1_000 : 0);
	}
}
