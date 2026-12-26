package it.trapanimafia.world.live.mare;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.live.mare.Viaggio.Ormeggio;
import it.trapanimafia.world.live.mare.Viaggio.Stato;

import java.util.ArrayList;
import java.util.List;

/**
 * The ships that come and go in the harbour of Trapani (phase 9 [9], [1, 2]): which, when, from where. Everything follows from the clock of the town and from what the
 * day has of its own, so nobody has to keep a ship anywhere: the clients draw it where it is (NaviRenderer), the town does what it does when it is in.
 * <p>
 * The mouth of the harbour is between the long breakwater of the Colombaia and the one before the salt pans; from there the channel goes north and then east, along the
 * quays of the old town.
 */
public final class Navigazione {
	/** The quay where the cruise ships lie, between the Molo della Sanità and the piers of the hydrofoils: from the corner to the first pier, along the water. */
	private static final double QUAY_X = -300, QUAY_Z = 466.1, QUAY_DX = 0.99846, QUAY_DZ = 0.0555;
	/** The water between the quay and the side of a ship, where the fenders are, in blocks. */
	private static final double GAP = 1.8;
	/** Where the cruise ship lies, with its bow to the east. */
	public static final Ormeggio CRUISE = berth("garibaldi", QUAY_X, QUAY_Z, Nave.CROCIERA.beam / 2 + GAP);
	/** When it is in and when it leaves, in hours. */
	public static final double CRUISE_IN = 8, CRUISE_OUT = 17.75;

	/** The gates in the fence of the passenger quays, which OpenStreetMap draws whole: the middle of each and how wide it is on each side. */
	private static final double[][] GATES = {{-304.5, 437.4, 3.6}, {-171, 449.5, 3.2}, {-411, 416.9, 2.6}};

	/** From the sea into the harbour, and back: the same channel for everybody. */
	private static final double[][] CHANNEL = {{-6400, 4300}, {-4600, 3500}, {-3000, 2700}, {-1900, 1950}, {-1440, 1640}, {-1275, 1400}, {-1190, 1150}, {-1115, 890}};
	private static final double[][] IN = {{-975, 670}, {-770, 580}, {-570, 545}, {-430, 526}};
	private static final double[][] TURN = {{-170, 524}, {-30, 548}, {75, 612}, {105, 695}, {40, 768}, {-90, 765}, {-250, 690}, {-420, 630}, {-620, 600}, {-820, 620}, {-1000, 730}};

	/** The two berths of the hydrofoils that come and go, in the basin between the third and the fourth finger pier: bow to the sea, they come in astern. */
	public static final Ormeggio HYDROFOIL_A = new Ormeggio("aliscafo_a", -99.2, 492, 0, 0, 1), HYDROFOIL_B = new Ormeggio("aliscafo_b", -119.6, 492, 0, 0, 1);
	/** Out at sea towards Favignana, as far as one sees them go. */
	private static final double[][] EGADI = {{-2100, 2080}, {-1440, 1640}, {-1275, 1400}, {-1190, 1150}, {-1115, 890}};
	/** From the inner harbour to the mouth of the basin, and back out of it. */
	private static final double[][] BASIN_IN = {{-260, 532}, {-160, 548}}, BASIN_OUT = {{-110, 562}, {-300, 548}};
	/**
	 * The hydrofoils of a day in winter, {arrives, leaves}, in hours: the first comes from Favignana, where they spend the night, the last goes back there; a timetable
	 * of their kind, not a copy of the real one.
	 */
	private static final double[][] HYDROFOILS = {{6.6, 7.25}, {8.35, 9}, {10.85, 11.5}, {13.6, 14.25}, {16.1, 16.75}, {17.85, 18.5}, {20, 20.75}};

	private static final Rotta CRUISE_WAY_IN = new Rotta(join(CHANNEL, IN, new double[][] {Viaggio.off(CRUISE)}), Nave.CROCIERA, true, CRUISE.yaw());
	private static final Rotta CRUISE_WAY_OUT = new Rotta(join(new double[][] {Viaggio.off(CRUISE)}, TURN, back(CHANNEL)), Nave.CROCIERA, false, CRUISE.yaw());

	private Navigazione() {
	}

	/** A berth along the quay of the old town: the middle of the ship, so far off the edge of the quay. */
	private static Ormeggio berth(String name, double x, double z, double off) {
		return new Ormeggio(name, x - QUAY_DZ * off, z + QUAY_DX * off, (float) Math.toDegrees(Math.atan2(-QUAY_DX, QUAY_DZ)), -QUAY_DZ, QUAY_DX);
	}

	static double[][] join(double[][]... parts) {
		List<double[]> out = new ArrayList<>();
		for (double[][] p : parts) {
			out.addAll(List.of(p));
		}
		return out.toArray(double[][]::new);
	}

	static double[][] back(double[][] way) {
		double[][] out = new double[way.length][];
		for (int i = 0; i < way.length; i++) {
			out[i] = way[way.length - 1 - i];
		}
		return out;
	}

	/** The moment of an hour of a day, on the clock of the town. */
	public static double clock(long day, double hour) {
		return day * 24000.0 - 6000 + hour * 1000;
	}

	/** The voyage of the cruise ship of a day, or null when none comes. */
	public static Viaggio cruise(long day) {
		return DailyEvents.of(day) != DailyEvents.Event.CROCIERA ? null : new Viaggio(Nave.CROCIERA, CRUISE, CRUISE_WAY_IN, CRUISE_WAY_OUT, clock(day, CRUISE_IN), clock(day, CRUISE_OUT));
	}

	private static final java.util.Map<Ormeggio, Rotta[]> HYDROFOIL_WAYS = new java.util.HashMap<>();

	/** The way in from the sea to a berth of the hydrofoils, and the way out from it. */
	private static Rotta[] ways(Ormeggio berth) {
		return HYDROFOIL_WAYS.computeIfAbsent(berth, b -> new Rotta[] {new Rotta(join(EGADI, IN, BASIN_IN, new double[][] {Viaggio.off(b)}), Nave.ALISCAFO, true, b.yaw()),
				new Rotta(join(new double[][] {Viaggio.off(b)}, BASIN_OUT, back(IN), back(EGADI)), Nave.ALISCAFO, false, b.yaw())});
	}

	/** The hydrofoils of a day: none when the maestrale blows; the two berths take them in turn. */
	public static List<Viaggio> hydrofoils(long day) {
		List<Viaggio> out = new ArrayList<>();
		if (it.trapanimafia.core.CityWeather.of(day) == it.trapanimafia.core.CityWeather.Wind.MAESTRALE) {
			return out;
		}
		for (int k = 0; k < HYDROFOILS.length; k++) {
			Ormeggio berth = k % 2 == 0 ? HYDROFOIL_A : HYDROFOIL_B;
			Rotta[] way = ways(berth);
			out.add(new Viaggio(Nave.ALISCAFO, berth, way[0], way[1], clock(day, HYDROFOILS[k][0]), clock(day, HYDROFOILS[k][1])));
		}
		return out;
	}

	/** Whether the barge of the restoration of the Colombaia works on a day: told by who knows of the building sites. */
	public static volatile java.util.function.LongPredicate CANTIERE = day -> false;
	/** Along the breakwater of the islet, on the side of the harbour. */
	public static final Ormeggio COLOMBAIA = new Ormeggio("colombaia", -1476.5, 702.4, -18.4f, 0.949, -0.316);
	private static final double[][] CHIATTA_WAY = {{-430, 640}, {-620, 602}, {-820, 622}, {-1000, 690}, {-1250, 690}};
	/** Out in the morning and again after lunch: {arrives, leaves}. */
	private static final double[][] CHIATTA = {{8.2, 12.2}, {14, 16.8}};
	private static final Rotta CHIATTA_IN = new Rotta(join(CHIATTA_WAY, new double[][] {Viaggio.off(COLOMBAIA)}), Nave.CHIATTA, true, COLOMBAIA.yaw()),
			CHIATTA_OUT = new Rotta(join(new double[][] {Viaggio.off(COLOMBAIA)}, back(CHIATTA_WAY)), Nave.CHIATTA, false, COLOMBAIA.yaw());

	/** The barge that takes stone to the Colombaia, on the days its restoration is at work (leftover of the ninth phase [14]). */
	public static List<Viaggio> chiatta(long day) {
		List<Viaggio> out = new ArrayList<>();
		if (CANTIERE.test(day)) {
			for (double[] h : CHIATTA) {
				out.add(new Viaggio(Nave.CHIATTA, COLOMBAIA, CHIATTA_IN, CHIATTA_OUT, clock(day, h[0]), clock(day, h[1])));
			}
		}
		return out;
	}

	/** Whether the ship of the navy is in on a day: told by who knows of the armed forces (phase 28 [FA-39]). The same on both sides. */
	public static volatile java.util.function.LongPredicate MARINA = day -> false;
	/** Where she lies, on the quay of the cruise ships: they never come on the same day; from when to when. */
	public static final Ormeggio ZEFIRA = berth("zefira", QUAY_X, QUAY_Z, Nave.ZEFIRA.beam / 2 + GAP);
	public static final double MARINA_IN = 7.5, MARINA_OUT = 21;
	private static final Rotta ZEFIRA_IN = new Rotta(join(CHANNEL, IN, new double[][] {Viaggio.off(ZEFIRA)}), Nave.ZEFIRA, true, ZEFIRA.yaw()),
			ZEFIRA_OUT = new Rotta(join(new double[][] {Viaggio.off(ZEFIRA)}, TURN, back(CHANNEL)), Nave.ZEFIRA, false, ZEFIRA.yaw());

	/** The voyage of the ship of the navy of a day, or null. */
	public static Viaggio marina(long day) {
		return MARINA.test(day) && cruise(day) == null ? new Viaggio(Nave.ZEFIRA, ZEFIRA, ZEFIRA_IN, ZEFIRA_OUT, clock(day, MARINA_IN), clock(day, MARINA_OUT)) : null;
	}

	/** Every voyage that is going on at a moment: those of the day, those that come for the next one, those that left the day before. */
	public static List<Viaggio> voyages(double clock) {
		long day = (long) Math.floor((clock + 6000) / 24000);
		List<Viaggio> out = new ArrayList<>();
		for (long d = day - 1; d <= day + 1; d++) {
			Viaggio cruise = cruise(d);
			if (cruise != null && clock >= cruise.from() && clock <= cruise.to()) {
				out.add(cruise);
			}
			Viaggio navy = marina(d);
			if (navy != null && clock >= navy.from() && clock <= navy.to()) {
				out.add(navy);
			}
			for (Viaggio v : hydrofoils(d)) {
				if (clock >= v.from() && clock <= v.to()) {
					out.add(v);
				}
			}
			for (Viaggio v : chiatta(d)) {
				if (clock >= v.from() && clock <= v.to()) {
					out.add(v);
				}
			}
		}
		return out;
	}

	/** Every ship that is somewhere to be seen at a moment. */
	public static List<Stato> at(double clock) {
		List<Stato> out = new ArrayList<>();
		for (Viaggio v : voyages(clock)) {
			out.add(v.at(clock));
		}
		return out;
	}

	/** Whether one goes through the fence of the quays at a column. */
	public static boolean gate(int x, int z) {
		for (double[] g : GATES) {
			if (Math.abs(x + 0.5 - g[0]) < g[2] && Math.abs(z + 0.5 - g[1]) < 6) {
				return true;
			}
		}
		return false;
	}

	/** Where the gangway of the cruise ship goes: no bollard and no rope there. */
	public static boolean landing(int x, int z) {
		double[] foot = gangway();
		double off = -(Nave.ZEFIRA.beam / 2 + GAP) - 1.5, nx = ZEFIRA.x() - QUAY_DX * Nave.ZEFIRA.door - QUAY_DZ * off, nz = ZEFIRA.z() - QUAY_DZ * Nave.ZEFIRA.door + QUAY_DX * off;
		return Math.abs(x + 0.5 - foot[0]) < 3 && Math.abs(z + 0.5 - foot[1]) < 6 || Math.abs(x + 0.5 - nx) < 3 && Math.abs(z + 0.5 - nz) < 5;
	}

	/** The foot of the gangway of the cruise ship, on the quay, {x, z}. */
	public static double[] gangway() {
		double along = -Nave.CROCIERA.door, off = -(Nave.CROCIERA.beam / 2 + GAP) - 2.5;
		return new double[] {CRUISE.x() + QUAY_DX * along - QUAY_DZ * off, CRUISE.z() + QUAY_DZ * along + QUAY_DX * off};
	}
}
