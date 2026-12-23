package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.HashMap;
import java.util.Map;

/**
 * What holds the people round a parish together (phase 23 [CC-50]): food, children, words, shelter, feasts; from 0 to 100. Nothing here is won for ever: left alone each thread goes back, day after day, to
 * what the volunteers can do by themselves. It is not a score of anybody. Pure.
 */
public record Rete(Map<String, Double> fili, long giorno) {
	public static final Codec<Rete> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("fili").forGetter(Rete::fili), Codec.LONG.fieldOf("giorno").forGetter(Rete::giorno)).apply(i, Rete::new));

	public enum Filo {
		CIBO, BAMBINI, PAROLE, RIPARO, FESTA;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What is left of what is above the usual, each day. */
	private static final double RESTA = 0.94;

	/** What the volunteers do by themselves. */
	static double solito(long parish, Filo f) {
		return 14 + Math.floorMod(CityHash.mix(parish * 53 + f.ordinal()), 22L);
	}

	public static Rete nuova(long day) {
		return new Rete(Map.of(), day);
	}

	public double di(long parish, Filo f) {
		return fili.getOrDefault(f.key(), solito(parish, f));
	}

	public Rete fino(long parish, long day) {
		if (day <= giorno) {
			return this;
		}
		Map<String, Double> next = new HashMap<>();
		double left = Math.pow(RESTA, day - giorno);
		for (Filo f : Filo.values()) {
			if (fili.containsKey(f.key())) {
				double usual = solito(parish, f), now = usual + (fili.get(f.key()) - usual) * left;
				if (now - usual > 0.5) {
					next.put(f.key(), now);
				}
			}
		}
		return new Rete(Map.copyOf(next), day);
	}

	/** Somebody has done something: the more there is already, the less one more hand is felt. */
	public Rete con(long parish, Filo f, double much) {
		Map<String, Double> next = new HashMap<>(fili);
		double now = di(parish, f);
		next.put(f.key(), Math.min(100, now + much * (1 - now / 130)));
		return new Rete(Map.copyOf(next), giorno);
	}

	/** From one to five, as it is drawn on the sheet. */
	public int nodi(long parish, Filo f) {
		return Math.clamp((int) (di(parish, f) / 20) + 1, 1, 5);
	}

	/** How it is on the whole, from 0 to 4. */
	public int viva(long parish) {
		double sum = 0;
		for (Filo f : Filo.values()) {
			sum += di(parish, f);
		}
		return Math.min(4, (int) (sum / Filo.values().length / 20));
	}
}
