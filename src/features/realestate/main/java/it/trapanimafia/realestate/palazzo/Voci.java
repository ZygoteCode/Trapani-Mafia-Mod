package it.trapanimafia.realestate.palazzo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * What the building says of who lives there (phase 21 [CI-27]): what one has done goes up and down the stairs, and at every floor it grows a little; after ten days nobody talks about it any more.
 * Whoever says that it did not go that way stops it, once. Pure.
 */
public final class Voci {
	/** What people talk about; whether it does harm. */
	public enum Fatto {
		RUMORE(true), FAVORE(false), MOROSO(true), LITE(true), PACE(false), LAVORI(true), AMMINISTRATORE(false), VACANZE(true), TRASLOCO(false);

		public final boolean male;

		Fatto(boolean harm) {
			male = harm;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public record Voce(Fatto che, long giorno, boolean smentita) {
		static final Codec<Voce> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Fatto::valueOf, Fatto::name).fieldOf("che").forGetter(Voce::che), Codec.LONG.fieldOf("giorno").forGetter(Voce::giorno),
				Codec.BOOL.optionalFieldOf("smentita", false).forGetter(Voce::smentita)).apply(i, Voce::new));
	}

	/** For how many days one talks about something, and how many things at a time. */
	public static final int DURA = 10, QUANTE = 3;

	private Voci() {
	}

	/** Something new to talk about: the last first, never the same twice on a day. */
	public static List<Voce> aggiunge(List<Voce> all, Fatto what, long day) {
		List<Voce> out = new ArrayList<>();
		out.add(new Voce(what, day, false));
		for (Voce v : all) {
			if (v.che != what && day - v.giorno <= DURA && out.size() < QUANTE) {
				out.add(v);
			}
		}
		return List.copyOf(out);
	}

	/** How a neighbour tells it: 0 as it was, 1 a little more, 2 as it never was; -1 when they do not talk about it any more. The farther from the day, and from floor to floor, the more it has grown. */
	public static int versione(Voce v, long listener, long day) {
		long old = day - v.giorno;
		if (v.smentita || old < 0 || old > DURA) {
			return -1;
		}
		int floor = (int) Math.floorMod(CityHash.mix(listener ^ v.giorno * 31), 3L);
		return (int) Math.min(2, (old + floor) / 3);
	}

	/** What a neighbour has to say, or null. */
	public static Voce racconta(List<Voce> all, long listener, long day) {
		List<Voce> good = all.stream().filter(v -> versione(v, listener, day) >= 0).toList();
		return good.isEmpty() ? null : good.get((int) Math.floorMod(CityHash.mix(listener * 7 + day), (long) good.size()));
	}

	/** The same voices, one of which has been denied. */
	public static List<Voce> smentisce(List<Voce> all, Voce what) {
		return all.stream().map(v -> v.equals(what) ? new Voce(v.che, v.giorno, true) : v).toList();
	}

	/** How much the building thinks less of somebody on a day for what is said and has grown too much. */
	public static int danno(List<Voce> all, long day) {
		return (int) all.stream().filter(v -> v.che.male && !v.smentita && day - v.giorno == 6).count();
	}
}
