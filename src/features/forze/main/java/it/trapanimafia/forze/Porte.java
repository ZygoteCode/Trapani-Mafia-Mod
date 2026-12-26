package it.trapanimafia.forze;

import java.util.ArrayList;
import java.util.List;

/**
 * What one has to pass through (phase 28 [FA-45, FA-49]): rings in the air over the sea, pairs of buoys in the harbour; and the target flown from the ground, that one keeps before one's nose. Where they are, whether one has been through them.
 * Pure.
 */
public final class Porte {
	/** One: its middle, the way one goes through it, how wide it is from the middle; {@code acqua} two buoys instead of a ring. */
	public record Porta(double x, double y, double z, float yaw, double raggio, boolean acqua) {
	}

	/** A course: its gates, where one begins, how long one has in ticks, whether the target comes first. */
	public record Percorso(String id, List<Porta> porte, double[] inizio, int tempo, boolean segue) {
	}

	/** The points of each course, one after the other; the way through each looks at the next. */
	private static final double[][] PRIMO = {{-1600, 190, -4300}, {-1650, 200, -4560}, {-1820, 215, -4790}, {-2080, 230, -4930}, {-2380, 235, -4920}, {-2640, 225, -4780}, {-2820, 210, -4550}, {-2880, 195, -4290}},
			NAVIGA = {{-1500, 230, -4200}, {-1300, 260, -5100}, {-1900, 300, -5950}, {-3000, 330, -6350}, {-4100, 290, -5900}, {-4600, 240, -4950}, {-4000, 200, -4050}, {-3000, 190, -3700}},
			SCENDE = {{-3400, 300, -5400}, {-3950, 270, -5150}, {-4500, 235, -4800}, {-4950, 200, -4350}, {-5300, 165, -3850}, {-5600, 132, -3300}};
	/** Down along the jetty and out of the basin by the way of the launch, round the end of it, and back to the quay. */
	private static final double[][] USCITA = {{-942, 384}, {-944, 419}, {-985, 429}, {-1040, 425}, {-1090, 452}, {-1104, 520}, {-1076, 602}, {-1010, 652}},
			RITORNO = {{-942, 384}, {-944, 419}, {-985, 429}, {-1040, 425}, {-1090, 452}, {-1104, 520}, {-1076, 602}, {-1010, 652}, {-930, 672}, {-840, 675}, {-745, 672}, {-690, 655}, {-745, 640}, {-840, 648}, {-930, 640}, {-1010, 622}, {-1062, 572}, {-1086, 505}, {-1096, 456}, {-1060, 424}, {-985, 427}, {-942, 418}, {-940, 382}};
	/** Where the boat of who learns is moored, and which way it looks. */
	static final double[] ORMEGGIO = {-945, 349.9, 90};
	private static final double ANELLO = 11, BOE = 4.2;

	private static final List<Percorso> TUTTI = List.of(aria("primo", PRIMO, ANELLO, 2_200, false), aria("naviga", NAVIGA, 15, 6_600, false), aria("esame", SCENDE, 12, 3_000, true), mare("uscita", USCITA, 2_400), mare("ritorno", RITORNO, 5_400));

	private Porte() {
	}

	public static Percorso di(String id) {
		return TUTTI.stream().filter(p -> p.id.equals(id)).findFirst().orElseThrow();
	}

	static List<Percorso> tutti() {
		return TUTTI;
	}

	/** At each point the way from the one before to the one after. */
	private static List<Porta> porte(double[][] at, double wide, boolean water) {
		List<Porta> out = new ArrayList<>();
		for (int k = 0; k < at.length; k++) {
			double[] a = at[Math.max(0, k - 1)], b = at[Math.min(at.length - 1, k + 1)];
			int z = water ? 1 : 2;
			out.add(new Porta(at[k][0], water ? 63 : at[k][1], at[k][z], (float) Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[z] - a[z])), wide, water));
		}
		return List.copyOf(out);
	}

	private static Percorso aria(String id, double[][] at, double wide, int time, boolean follow) {
		List<Porta> all = porte(at, wide, false);
		Porta p = all.getFirst();
		double a = Math.toRadians(p.yaw), back = 330;
		return new Percorso(id, all, new double[] {p.x + Math.sin(a) * back, p.y - 14, p.z - Math.cos(a) * back, p.yaw}, time, follow);
	}

	private static Percorso mare(String id, double[][] at, int time) {
		return new Percorso(id, porte(at, BOE, true), ORMEGGIO, time, false);
	}

	/** Whether one has gone through it from a tick to the next, the right way round. */
	public static boolean passa(Porta p, double[] a, double[] b) {
		double t = Math.toRadians(p.yaw), nx = -Math.sin(t), nz = Math.cos(t), da = (a[0] - p.x) * nx + (a[2] - p.z) * nz, db = (b[0] - p.x) * nx + (b[2] - p.z) * nz;
		if (da > 0 || db <= 0) {
			return false;
		}
		double f = -da / Math.max(1e-9, db - da), x = a[0] + (b[0] - a[0]) * f - p.x, y = a[1] + (b[1] - a[1]) * f - p.y, z = a[2] + (b[2] - a[2]) * f - p.z;
		return p.acqua ? Math.hypot(x, z) <= p.raggio + 0.6 : Math.sqrt(x * x + y * y + z * z) <= p.raggio + 1.5;
	}

	/** Whether it has been left behind, missed: one is well beyond it. */
	public static boolean persa(Porta p, double x, double z) {
		double t = Math.toRadians(p.yaw), ahead = (x - p.x) * -Math.sin(t) + (z - p.z) * Math.cos(t);
		return ahead > 14 && Math.hypot(x - p.x, z - p.z) > p.raggio * 3 + 14;
	}

	// ------------------------------------------------------------------ the target flown from the ground

	/** How near one has to be to it and how far at the most; within how many degrees of the nose; for how many ticks. */
	public static final double VICINO = 14, LONTANO = 95, CONO = 22;
	public static final int SEGUE = 460;
	private static final double RX = 1050, RZ = 780, CX = -2900, CZ = -5600, GIRO = 3_900;

	/** Where it is so many ticks after it has been let go: {x, y, z, yaw}. A wide round that undulates, a little slower than the jet at its middle pace. */
	public static double[] bersaglio(double ticks) {
		double a = ticks / GIRO * 2 * Math.PI + 0.6, x = CX + RX * Math.cos(a), z = CZ - RZ * Math.sin(a) + 130 * Math.sin(3 * a), y = 250 + 42 * Math.sin(2.3 * a);
		double b = a + 0.002, x1 = CX + RX * Math.cos(b), z1 = CZ - RZ * Math.sin(b) + 130 * Math.sin(3 * b);
		return new double[] {x, y, z, Math.toDegrees(Math.atan2(-(x1 - x), z1 - z))};
	}

	/** Whether who is there, with their nose that way, keeps it: neither on it nor far, and before them. */
	public static boolean segue(double[] me, double[] nose, double[] target) {
		double dx = target[0] - me[0], dy = target[1] - me[1], dz = target[2] - me[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		return len >= VICINO && len <= LONTANO && (dx * nose[0] + dy * nose[1] + dz * nose[2]) / Math.max(1e-9, len) >= Math.cos(Math.toRadians(CONO));
	}

	/** Where one begins when the target comes first: behind it, its way. */
	static double[] dietro() {
		double[] t = bersaglio(0);
		double a = Math.toRadians(t[3]);
		return new double[] {t[0] + Math.sin(a) * 110, t[1] - 10, t[2] - Math.cos(a) * 110, t[3]};
	}
}
