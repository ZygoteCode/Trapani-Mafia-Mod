package it.trapanimafia.civic;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The traffic plan of the town as a game of government (phase 19 [UL-46]): eight measures to put together, four zones, and what comes of a package, against the
 * town as it is: the cars of the busy hour, the minutes of a usual trip, the noise, the takings of the shops, the esteem of who lives there, the money of the
 * Comune, the votes of the council. A part of the cars kept out of a zone goes round by another; less traffic makes a street pleasant and its shops too, but
 * who is asked to pay or to leave the car grumbles. No package is the best on everything: that is the point. A simple model with figures of the game, declared;
 * no real plan, no real council. Pure.
 */
public final class PianoTraffico {
	/** The measures: the evening ZTL all the year round, the blue stripes dearer, the free pollicino from the interchange car park, the cycle lane, the streets
	 * of the schools closed at the bells, thirty an hour in the narrow streets, the speed cameras kept on [NC3-125], two pairs of streets made one way. The cents they bring or cost the Comune in a month of the
	 * game. */
	public enum Misura {
		ZTL_SERA(90_000), SOSTA_CARA(220_000), NAVETTA(-240_000), CICLABILE(-180_000), SCUOLE(-40_000), ZONA_30(-70_000), AUTOVELOX(160_000), SENSI_UNICI(-60_000);

		public final long cents;

		Misura(long cents) {
			this.cents = cents;
		}
	}

	/** The zones: the cars of the busy hour today, how many its streets take, the minutes of a usual trip with the streets empty. */
	public enum Zona {
		CENTRO(520, 500, 7), NUOVA(980, 1_000, 6), LUNGOMARE(640, 760, 5), PERIFERIA(560, 800, 5.5);

		final double cars, room, free;

		Zona(double cars, double room, double free) {
			this.cars = cars;
			this.room = room;
			this.free = free;
		}

		/** The zone of a quarter of the town (Quartiere), the outskirts for the others. */
		public static Zona of(String quarter) {
			return switch (quarter == null ? "" : quarter) {
				case "CENTRO", "SAN_PIETRO" -> CENTRO;
				case "BORGO", "ANNUNZIATA" -> NUOVA;
				case "LUNGOMARE", "CAPPUCCINELLI" -> LUNGOMARE;
				default -> PERIFERIA;
			};
		}
	}

	/** A zone with a package: the cars, the minutes, the decibels, the takings in per cent, the points of esteem, against the town with none. */
	public record Voce(double cars, double minutes, double noise, double shops, double esteem) {
	}

	/** What comes of a package. */
	public record Esito(Map<Zona, Voce> zones, long cents) {
		public double esteem() {
			return zones.values().stream().mapToDouble(Voce::esteem).average().orElse(0);
		}

		public double minutes() {
			return zones.values().stream().mapToDouble(Voce::minutes).average().orElse(0);
		}
	}

	/** The seats of the council, and how many votes a plan needs. */
	public static final int SEATS = 24, MAJORITY = 13;
	/** From how much esteem in the town somebody who is not in the council yet may bring a plan to it. */
	public static final int HEARD = 20;

	private PianoTraffico() {
	}

	private static double[] cars(Set<Misura> plan) {
		double[] out = new double[Zona.values().length];
		int c = Zona.CENTRO.ordinal(), n = Zona.NUOVA.ordinal(), l = Zona.LUNGOMARE.ordinal(), p = Zona.PERIFERIA.ordinal();
		for (Zona z : Zona.values()) {
			out[z.ordinal()] = z.cars;
		}
		if (plan.contains(Misura.SCUOLE)) {
			for (int k = 0; k < out.length; k++) {
				out[k] *= 0.97;
			}
		}
		if (plan.contains(Misura.ZONA_30)) {
			out[c] *= 0.97;
			out[p] *= 0.97;
		}
		if (plan.contains(Misura.AUTOVELOX)) {
			out[n] *= 0.985;
			out[l] *= 0.985;
		}
		if (plan.contains(Misura.SENSI_UNICI)) {
			out[n] *= 0.98; // who only cut through goes elsewhere, and a little of that is no longer driven at all
			out[p] += Zona.NUOVA.cars * 0.008;
		}
		if (plan.contains(Misura.NAVETTA)) {
			out[c] *= 0.88;
			out[n] *= 0.94;
			out[p] += 14; // who leaves the car at the interchange drives there first
		}
		if (plan.contains(Misura.CICLABILE)) {
			out[n] *= 0.93;
			out[l] *= 0.96;
		}
		if (plan.contains(Misura.SOSTA_CARA)) {
			double gone = out[c] * 0.10 + out[n] * 0.08;
			out[c] *= 0.90;
			out[n] *= 0.92;
			out[p] += gone * 0.2;
		}
		if (plan.contains(Misura.ZTL_SERA)) {
			double gone = out[c] * 0.16;
			out[c] -= gone;
			out[n] += gone * 0.55;
			out[l] += gone * 0.15;
		}
		return out;
	}

	private static double minutes(Zona z, double cars, Set<Misura> plan) {
		boolean slow = plan.contains(Misura.ZONA_30) && (z == Zona.CENTRO || z == Zona.PERIFERIA);
		// the cycle lane takes some of the room of the avenue
		double room = z.room * (z == Zona.NUOVA && plan.contains(Misura.CICLABILE) ? 0.94 : 1);
		// one way only: nobody has to wait for who comes against, but one goes round the block
		boolean round = z == Zona.NUOVA && plan.contains(Misura.SENSI_UNICI);
		room *= round ? 1.14 : 1;
		return z.free * (slow ? 1.08 : 1) * (round ? 1.05 : 1) * (1 + 0.6 * Math.pow(cars / room, 4));
	}

	private static double noise(Zona z, double cars, Set<Misura> plan) {
		return 66 + 10 * Math.log10(cars / 600) - (plan.contains(Misura.ZONA_30) && (z == Zona.CENTRO || z == Zona.PERIFERIA) ? 2.5 : 0)
				- (plan.contains(Misura.AUTOVELOX) && (z == Zona.NUOVA || z == Zona.LUNGOMARE) ? 0.9 : 0);
	}

	/** What a measure takes from the shops of a zone, or gives them, whatever the traffic: who no longer comes by car, who comes by the shuttle. */
	private static double custom(Misura m, Zona z) {
		return switch (m) {
			case ZTL_SERA -> z == Zona.CENTRO ? -6 : 0;
			case SOSTA_CARA -> z == Zona.CENTRO ? -4 : z == Zona.NUOVA ? -5 : 0;
			case NAVETTA -> z == Zona.CENTRO ? 4 : z == Zona.NUOVA ? 1 : 0;
			case CICLABILE -> z == Zona.NUOVA ? -3 : z == Zona.LUNGOMARE ? 2 : 0;
			case SCUOLE -> 0;
			case ZONA_30 -> z == Zona.CENTRO ? 1 : 0;
			case AUTOVELOX -> 0;
			case SENSI_UNICI -> z == Zona.NUOVA ? -2 : 0;
		};
	}

	/** What the people of a zone say of a measure by itself, whatever the traffic. */
	private static double heart(Misura m, Zona z) {
		return switch (m) {
			case ZTL_SERA -> z == Zona.CENTRO ? 1 : z == Zona.NUOVA ? -4 : 0;
			case SOSTA_CARA -> z == Zona.CENTRO ? -6 : z == Zona.NUOVA ? -7 : -2;
			case NAVETTA -> z == Zona.LUNGOMARE ? 1 : 4;
			case CICLABILE -> z == Zona.NUOVA ? -3 : z == Zona.LUNGOMARE ? 4 : 0;
			case SCUOLE -> 4;
			case ZONA_30 -> z == Zona.CENTRO || z == Zona.PERIFERIA ? 2 : -2;
			case AUTOVELOX -> z == Zona.CENTRO ? 0 : -4;
			case SENSI_UNICI -> z == Zona.NUOVA ? -3 : 0;
		};
	}

	/** What comes of a package, zone by zone, and for the money of the Comune. */
	public static Esito of(Set<Misura> plan) {
		double[] before = cars(Set.of()), after = cars(plan);
		Map<Zona, Voce> zones = new EnumMap<>(Zona.class);
		long cents = 0;
		for (Misura m : plan) {
			cents += m.cents;
		}
		for (Zona z : Zona.values()) {
			double was = before[z.ordinal()], is = after[z.ordinal()], m0 = minutes(z, was, Set.of()), m1 = minutes(z, is, plan), n0 = noise(z, was, Set.of()), n1 = noise(z, is, plan);
			// a quiet street makes people stop at the windows, most where one walks
			double shops = (z == Zona.CENTRO || z == Zona.NUOVA ? 18 : 7) * (1 - is / was), esteem = 40 * (m0 - m1) / m0 + 1.6 * (n0 - n1);
			for (Misura m : plan) {
				shops += custom(m, z);
				esteem += heart(m, z);
			}
			zones.put(z, new Voce(is, m1, n1, shops, esteem));
		}
		return new Esito(zones, cents);
	}

	/**
	 * How many of the twenty-four vote for a package: half of them to begin with, moved by what the town says of it, by the money, by the shopkeepers of the
	 * centre, a little by who brings it.
	 */
	public static int votes(Set<Misura> plan, int esteemOfWhoAsks) {
		if (plan.isEmpty()) {
			return 0;
		}
		Esito e = of(plan);
		long money = e.cents() >= 0 ? 2 : e.cents() < -300_000 ? -4 : -1;
		double shops = Math.min(0, e.zones().get(Zona.CENTRO).shops()) * 0.7 + Math.min(0, e.zones().get(Zona.NUOVA).shops()) * 0.4;
		return (int) Math.clamp(Math.round(10.5 + e.esteem() * 0.55 + money + shops) + Math.min(3, Math.max(0, esteemOfWhoAsks) / 15), 0, SEATS);
	}

	/** The share of today's traffic a package leaves in a quarter, for the cars one really sees; the whole town for no quarter. */
	public static double traffic(Set<Misura> plan, String quarter) {
		double[] before = cars(Set.of()), after = cars(plan);
		if (quarter == null || quarter.isEmpty()) {
			double a = 0, b = 0;
			for (int k = 0; k < before.length; k++) {
				a += after[k];
				b += before[k];
			}
			return a / b;
		}
		int z = Zona.of(quarter).ordinal();
		return after[z] / before[z];
	}

	/** What the shops of a quarter take with a package, one being today. */
	public static double shops(Set<Misura> plan, String quarter) {
		return 1 + of(plan).zones().get(Zona.of(quarter)).shops() / 100;
	}

	/** A package as a number, a bit for each measure, and back. */
	public static int code(Set<Misura> plan) {
		int bits = 0;
		for (Misura m : plan) {
			bits |= 1 << m.ordinal();
		}
		return bits;
	}

	public static Set<Misura> decode(int bits) {
		Set<Misura> out = EnumSet.noneOf(Misura.class);
		for (Misura m : Misura.values()) {
			if ((bits >> m.ordinal() & 1) != 0) {
				out.add(m);
			}
		}
		return out;
	}
}
