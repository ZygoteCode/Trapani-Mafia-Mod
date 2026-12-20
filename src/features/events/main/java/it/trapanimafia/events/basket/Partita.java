package it.trapanimafia.events.basket;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.gen.CityHash;

/**
 * The Sunday match of the «Drepanum Basket» at the Palasport (phase 16 [NC-93]), as a pure function of the day and of the clock, so that it is the
 * same for whoever looks: four quarters of five possessions, each one a run to the other half dribbling, a pass, a shot, and the ball that goes in or
 * comes back off the ring; the defenders between their man and the basket, the two referees along the sides. The score on the board is that of a real
 * match: each possession seen stands for a few that are not. Teams and players invented.
 * <p>
 * Coordinates are in blocks from the middle of the court: x along its length (the baskets at its ends), z across it, y over the floor.
 */
public final class Partita {
	/** The hours of the match and of the warm-up before it. */
	public static final double WARM_UP = 17.75, FROM = 18.0, TO = 20.0;
	public static final int TICKS = (int) Math.round((TO - FROM) * 1000);
	public static final int QUARTERS = 4, PER_QUARTER = 5, POSSESSIONS = QUARTERS * PER_QUARTER;
	public static final double POSSESSION = (double) TICKS / POSSESSIONS;
	/** Who is on the floor: five of the home team, five visitors, two referees. */
	public static final int PLAYERS = 12, REFEREES = 10;
	/** Half the length and half the width of the court, where the ring is from the middle and how high. */
	public static final double HALF = 14, WIDTH = 7.5, RING = 12.9, RING_Y = 3.05;
	/** The numbers on the jerseys (the textures of tools/gen_cestisti.py). */
	public static final int[] HOME_NUMBERS = {4, 7, 9, 11, 15}, AWAY_NUMBERS = {5, 6, 8, 10, 13};
	/** The visiting teams, invented, one each Sunday. */
	public static final String[] VISITORS = {"libertas_peloritana", "pallacanestro_iblea", "cestistica_nebrodi", "aquile_dello_stretto", "virtus_belice", "folgore_madonie"};
	/** When, in a possession, the pass leaves, the shot begins, the ball leaves the shooter's hands, reaches the ring, is on the floor. */
	public static final double PASS = 0.45, CAUGHT = 0.56, SHOT = 0.58, RELEASE = SHOT + 11 / POSSESSION, RINGED = RELEASE + 10 / POSSESSION, DOWN = RINGED + 6 / POSSESSION;
	/** Where the five attackers go: the top, the two wings, the corner, the post (x towards the basket attacked). */
	private static final double[][] SPOTS = {{7.4, 0}, {9.4, -4.9}, {9.4, 4.9}, {12.7, -6.1}, {12.1, 2.6}};

	/** What somebody is doing: the clips of the models. */
	public enum Atto {
		ATTESA, CORSA, PALLEGGIO, TIRO, PASSAGGIO, DIFESA, FESTA, FISCHIO
	}

	public record Persona(double x, double z, float yaw, Atto act) {
	}

	/** The ball: where it is and whether it is in the air or on the floor by itself; when it is not free, the one who has it holds it. */
	public record Palla(double x, double y, double z, boolean free) {
	}

	public record Momento(Persona[] people, Palla ball, int home, int away, int quarter) {
	}

	private Partita() {
	}

	/** Whether the team plays on a day: Sundays out of summer. Pure. */
	public static boolean played(long day) {
		return CityCalendar.weekday(day) == 6 && !DailyEvents.summer(day);
	}

	/** Whether the home team wins the match of a day: a little more than half of the times. Pure. */
	public static boolean won(long day) {
		return Math.floorMod(CityHash.mix(day * 0xBA5CE7L), 100L) < 55;
	}

	/** The visitors of a day: the key of their name. Pure. */
	public static String visitors(long day) {
		return VISITORS[(int) Math.floorMod(CityHash.mix(day ^ 0x7155L), (long) VISITORS.length)];
	}

	/** The score at the end: {home, away}, with the winner the Gazzetta tells. Pure. */
	public static int[] finale(long day) {
		long h = CityHash.mix(day * 0x5C07EL + 1);
		int home = 62 + (int) Math.floorMod(h, 24L), gap = 1 + (int) Math.floorMod(h >>> 16, 14L);
		return won(day) ? new int[] {home, home - gap} : new int[] {home, home + gap};
	}

	/** The team that attacks in a possession, 0 home or 1 visitors, and the way it attacks: +1 towards the basket at +x. */
	static int team(int p) {
		return p % 2;
	}

	static int way(int p) {
		int quarter = p / PER_QUARTER;
		return (team(p) == 0 ? 1 : -1) * (quarter < 2 ? 1 : -1);
	}

	/** Who has the ball first and who shoots, among the five of the team (0-4), and where the shooter goes (a spot, not the top). */
	static int carrier(long day, int p) {
		return (int) Math.floorMod(CityHash.mix(day * 31 + p * 0x1F3L), 5L);
	}

	static int shooter(long day, int p) {
		int c = carrier(day, p);
		return (c + 1 + (int) Math.floorMod(CityHash.mix(day * 37 + p * 0x2E7L), 4L)) % 5;
	}

	/** Whether the shot of a possession goes in: seven of the ten of each team. */
	static boolean scores(long day, int p) {
		int t = team(p), k = p / 2, misses = 0;
		long h = CityHash.mix(day * 0x9A11L + t + 0x9E3779B97F4A7C15L);
		// three misses for each team, in places of its possessions chosen by the day; a place already taken passes to the next one
		boolean[] miss = new boolean[POSSESSIONS / 2];
		while (misses < 3) {
			int at = (int) Math.floorMod(h, (long) miss.length);
			while (miss[at]) {
				at = (at + 1) % miss.length;
			}
			miss[at] = true;
			misses++;
			h = CityHash.mix(h + 0x632BE59BD9B4E019L);
		}
		return !miss[k];
	}

	/** The points the board adds for a basket of a possession: the team's final score shared among its baskets. */
	static int points(long day, int p) {
		if (!scores(day, p)) {
			return 0;
		}
		int t = team(p), total = finale(day)[t], baskets = 0, before = 0;
		for (int q = t; q < POSSESSIONS; q += 2) {
			if (scores(day, q)) {
				if (q < p) {
					before++;
				}
				baskets++;
			}
		}
		int share = total / baskets, rest = total - share * baskets;
		return share + (before < rest ? 1 : 0);
	}

	/** Where the players of a possession stand once it is set: the attackers on their spots, each defender between his man and the basket. */
	static double[][] spots(long day, int p) {
		double[][] at = new double[PLAYERS][];
		int t = team(p), dir = way(p), c = carrier(day, p), s = shooter(day, p);
		int spotOfShooter = 1 + (int) Math.floorMod(CityHash.mix(day * 41 + p * 0x3D1L), 4L);
		int[] spotOf = new int[5];
		int next = 1;
		for (int k = 0; k < 5; k++) {
			if (k == c) {
				spotOf[k] = 0;
			} else if (k == s) {
				spotOf[k] = spotOfShooter;
			} else {
				while (next == spotOfShooter) {
					next++;
				}
				spotOf[k] = next++;
			}
		}
		for (int k = 0; k < 5; k++) {
			double[] spot = SPOTS[spotOf[k]];
			double ax = dir * spot[0], az = spot[1];
			at[t * 5 + k] = new double[] {ax, az};
			// the defender: a step and a half towards the basket from his man
			double bx = dir * RING - ax, bz = -az, len = Math.max(0.01, Math.hypot(bx, bz));
			at[(1 - t) * 5 + k] = new double[] {ax + bx / len * 1.4, az + bz / len * 1.4};
		}
		return at;
	}

	/** Where everybody is at the throw of the ball: each team in its half round the middle. */
	static double[][] tipOff() {
		double[][] at = new double[PLAYERS][];
		double[][] half = {{1.2, 0}, {3.5, -3}, {3.5, 3}, {6, -5.5}, {6, 5.5}};
		for (int k = 0; k < 5; k++) {
			at[k] = new double[] {-half[k][0], half[k][1]};
			at[5 + k] = new double[] {half[k][0], -half[k][1]};
		}
		return at;
	}

	private static double[] lerp(double[] a, double[] b, double t) {
		return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
	}

	private static float yaw(double fx, double fz) {
		return (float) Math.toDegrees(Math.atan2(-fx, fz));
	}

	private static double smooth(double t) {
		t = Math.clamp(t, 0, 1);
		return t * t * (3 - 2 * t);
	}

	/** Where the first referee stands once a possession is set: on the side, towards the half that is attacked. */
	static double referee(int p) {
		return way(p) * 6.5;
	}

	/** The score on the board after a number of possessions are over. */
	static int[] score(long day, double ticks) {
		int[] s = {0, 0};
		for (int p = 0; p < POSSESSIONS; p++) {
			if (ticks >= (p + DOWN) * POSSESSION) {
				s[team(p)] += points(day, p);
			}
		}
		return s;
	}

	/** Everything on the floor a number of ticks after the throw of the ball (less than 0 the warm-up, beyond the match the end). Pure. */
	public static Momento at(long day, double ticks) {
		Persona[] people = new Persona[PLAYERS];
		int[] score = score(day, ticks);
		if (ticks < 0 || ticks >= TICKS) {
			// the warm-up round the middle; at the end everybody where the last action left him, the winners celebrating
			boolean over = ticks >= TICKS, home = won(day);
			double[][] at = over ? spots(day, POSSESSIONS - 1) : tipOff();
			for (int k = 0; k < REFEREES; k++) {
				boolean party = over && (k < 5) == home;
				people[k] = new Persona(at[k][0], at[k][1], yaw(k < 5 ? 1 : -1, 0), party ? Atto.FESTA : Atto.ATTESA);
			}
			double ref = over ? referee(POSSESSIONS - 1) : 0;
			people[REFEREES] = new Persona(ref, -WIDTH - 0.9, 0, Atto.ATTESA);
			people[REFEREES + 1] = new Persona(-ref * 0.6, WIDTH + 0.9, 180, Atto.ATTESA);
			Palla still = over ? new Palla(at[0][0], 0.25, at[0][1] + 0.6, true) : new Palla(0, 0.25, 0, true);
			return new Momento(people, still, score[0], score[1], over ? QUARTERS : 1);
		}
		int p = Math.min(POSSESSIONS - 1, (int) (ticks / POSSESSION));
		double s = ticks / POSSESSION - p;
		int t = team(p), dir = way(p), c = t * 5 + carrier(day, p), sh = t * 5 + shooter(day, p);
		double[][] from = p == 0 ? tipOff() : spots(day, p - 1), to = spots(day, p);
		double move = smooth(s / PASS);
		for (int k = 0; k < REFEREES; k++) {
			double[] where = lerp(from[k], to[k], move);
			// the carrier dribbles from where he was to the top
			boolean attacker = k / 5 == t;
			Atto act;
			if (s < PASS) {
				act = k == c ? Atto.PALLEGGIO : Atto.CORSA;
			} else if (attacker) {
				act = k == c && s < CAUGHT ? Atto.PASSAGGIO : k == sh && s >= SHOT && s < DOWN + 0.05 ? Atto.TIRO : Atto.ATTESA;
			} else {
				act = Atto.DIFESA;
			}
			float face = attacker ? yaw(dir, 0) : yaw(-dir, 0);
			if (s < PASS && Math.hypot(to[k][0] - from[k][0], to[k][1] - from[k][1]) > 0.5) {
				face = yaw(to[k][0] - from[k][0], to[k][1] - from[k][1]);
			}
			people[k] = new Persona(where[0], where[1], face, act);
		}
		// the ball
		Persona carrier = people[c], shooter = people[sh];
		Palla ball;
		double rx = dir * RING;
		boolean in = scores(day, p);
		if (s < PASS) {
			ball = new Palla(carrier.x(), 0.6, carrier.z(), false);
		} else if (s < CAUGHT) {
			double f = (s - PASS) / (CAUGHT - PASS);
			ball = new Palla(carrier.x() + (shooter.x() - carrier.x()) * f, 1.3 + 0.5 * Math.sin(Math.PI * f), carrier.z() + (shooter.z() - carrier.z()) * f, true);
		} else if (s < RELEASE) {
			ball = new Palla(shooter.x(), 1.6, shooter.z(), false);
		} else if (s < RINGED) {
			double f = (s - RELEASE) / (RINGED - RELEASE), y0 = 2.6, y1 = RING_Y + 0.25;
			ball = new Palla(shooter.x() + (rx - shooter.x()) * f, y0 + (y1 - y0) * f + 2.2 * Math.sin(Math.PI * f), shooter.z() * (1 - f), true);
		} else if (s < DOWN) {
			double f = (s - RINGED) / (DOWN - RINGED);
			ball = in ? new Palla(rx, RING_Y + 0.25 - (RING_Y) * f, 0, true)
					: new Palla(rx - dir * 2.6 * f, RING_Y + 0.25 + 1.2 * Math.sin(Math.PI * f) - 1.6 * f, 2.2 * f * (p % 2 == 0 ? 1 : -1), true);
		} else {
			double f = Math.min(1, (s - DOWN) / (1 - DOWN));
			double bx = in ? rx : rx - dir * 2.6, bz = in ? 0 : 2.2 * (p % 2 == 0 ? 1 : -1);
			// on the floor, bouncing lower and lower, rolling a little towards the middle
			ball = new Palla(bx - dir * 1.5 * f, 0.25 + 0.9 * Math.abs(Math.sin(Math.PI * 3 * f)) * (1 - f), bz * (1 - f * 0.5), true);
		}
		// the referees go along the sides towards the half that is attacked; after a basket, the whistle
		double before = p == 0 ? 0 : referee(p - 1), after = referee(p), refX = before + (after - before) * move;
		boolean whistle = in && s >= DOWN && s < DOWN + 0.12, running = s < PASS && Math.abs(after - before) > 0.5;
		people[REFEREES] = new Persona(refX, -WIDTH - 0.9, 0, whistle ? Atto.FISCHIO : running ? Atto.CORSA : Atto.ATTESA);
		people[REFEREES + 1] = new Persona(-refX * 0.6, WIDTH + 0.9, 180, running ? Atto.CORSA : Atto.ATTESA);
		return new Momento(people, ball, score[0], score[1], 1 + p / PER_QUARTER);
	}
}
