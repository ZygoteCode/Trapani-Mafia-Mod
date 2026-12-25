package it.trapanimafia.realestate.abitare;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The light, the gas, the water and the line of a home just bought (phase 21 [CI-13]): what is still in the name of who lived there works, and has to be put in one's own within some days; what has
 * been closed has to be opened again, by a technician who comes in the morning and finds somebody at home, or goes. Who rents has them ready. Pure.
 *
 * @param dal   the day one came to live there
 * @param come  how each supply stands, in their order; {@code quando} the day the technician comes, or the paper is done; 0 when nobody has asked
 */
public record Contratti(long dal, List<Come> come, List<Long> quando) {
	public enum Come {
		/** In one's own name. */
		FATTO,
		/** Still in the name of who was there before: it works, for a while. */
		VOLTURA,
		/** Closed: it does not work until the technician has been. */
		CHIUSO
	}

	/** Within how many days a contract has to change its name; what it costs, and what opening one costs, in cents; between what hours the technician comes. */
	public static final int ENTRO = 12;
	public static final long VOLTURA = 1_800, ATTIVAZIONE = 3_200;
	public static final double DALLE = 9, ALLE = 13;

	static final Codec<Contratti> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("dal").forGetter(Contratti::dal),
			Codec.STRING.xmap(Come::valueOf, Come::name).listOf().fieldOf("come").forGetter(Contratti::come), Codec.LONG.listOf().fieldOf("quando").forGetter(Contratti::quando)).apply(i, Contratti::new));

	/** How one finds them: the water in the name of who sold, the line always closed, the gas half of the times, the light one in four. */
	public static Contratti trovati(String key, long day) {
		long h = Math.floorMod(CityHash.mix(key.hashCode() * 0x45D9F3BL), 1_000L);
		List<Come> how = List.of(h % 4 == 0 ? Come.CHIUSO : Come.VOLTURA, h / 10 % 2 == 0 ? Come.CHIUSO : Come.VOLTURA, Come.VOLTURA, Come.CHIUSO);
		return new Contratti(day, how, List.of(0L, 0L, 0L, 0L));
	}

	public Come di(Utenze u) {
		return come.get(u.ordinal());
	}

	public long quando(Utenze u) {
		return quando.get(u.ordinal());
	}

	public boolean finiti() {
		return come.stream().allMatch(c -> c == Come.FATTO);
	}

	private Contratti con(Utenze u, Come how, long when) {
		List<Come> c = new ArrayList<>(come);
		List<Long> q = new ArrayList<>(quando);
		c.set(u.ordinal(), how);
		q.set(u.ordinal(), when);
		return new Contratti(dal, List.copyOf(c), List.copyOf(q));
	}

	/** Whether something can be asked for now. */
	public boolean puo(Utenze u) {
		return di(u) != Come.FATTO && quando(u) == 0;
	}

	public long costo(Utenze u) {
		return di(u) == Come.VOLTURA ? VOLTURA : ATTIVAZIONE;
	}

	private static long lavorativo(long day) {
		long d = day + 1;
		while (CityCalendar.weekday(d) >= 5 || CityCalendar.holiday(d)) {
			d++;
		}
		return d;
	}

	/** Asks for one: the name changes by itself the next working day, the technician comes on it. */
	public Contratti chiede(Utenze u, long day) {
		return puo(u) ? con(u, di(u), lavorativo(day)) : this;
	}

	/** What happened with one of them. */
	public record Passo(Contratti contratti, List<Utenze> aperti, List<Utenze> chiusi, List<Utenze> mancati, List<Utenze> volturati) {
	}

	/** The time goes by: {@code casa} whether somebody is before the door to let the technician in. */
	public Passo passa(long day, double hour, boolean casa) {
		Contratti c = this;
		List<Utenze> open = new ArrayList<>(), shut = new ArrayList<>(), missed = new ArrayList<>(), named = new ArrayList<>();
		for (Utenze u : Utenze.values()) {
			long when = c.quando(u);
			switch (c.di(u)) {
				case VOLTURA -> {
					if (when > 0 && (day > when || day == when && hour >= DALLE)) {
						c = c.con(u, Come.FATTO, 0);
						named.add(u);
					} else if (when == 0 && day > dal + ENTRO) {
						c = c.con(u, Come.CHIUSO, 0);
						shut.add(u);
					}
				}
				case CHIUSO -> {
					if (when > 0 && day == when && hour >= DALLE && hour < ALLE && casa) {
						c = c.con(u, Come.FATTO, 0);
						open.add(u);
					} else if (when > 0 && (day > when || day == when && hour >= ALLE)) {
						c = c.con(u, Come.CHIUSO, 0);
						missed.add(u);
					}
				}
				default -> {
				}
			}
		}
		return new Passo(c, open, shut, missed, named);
	}

	/** Whether a technician is about on a morning. */
	public boolean tecnico(long day, double hour) {
		for (Utenze u : Utenze.values()) {
			if (di(u) == Come.CHIUSO && quando(u) == day && hour >= DALLE && hour < ALLE) {
				return true;
			}
		}
		return false;
	}
}
