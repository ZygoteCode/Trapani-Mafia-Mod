package it.trapanimafia.civic;

import it.trapanimafia.world.gen.CityHash;

/**
 * The shift of a player in the Polizia Municipale (phase 19 [UL-44]): in the middle of a crossing without lights one directs the traffic with the body, as the
 * officers of the town do: who sees the front or the back waits, who sees the side goes. How a change of hand is judged, by how long the street that went
 * had the way; the checks of the cars and of the parking tickets; the three grades and their pay by the hour: the tickets are not paid by the piece. Pure.
 */
public final class TurnoVigile {
	/** The grades and after how many shifts one has them; cents for an hour of the game. */
	static final String[] GRADES = {"ausiliario", "agente", "istruttore"};
	static final int[] GRADE_AT = {4, 12};
	static final long[] HOURLY = {850, 1_050, 1_250};
	/** A shift: an hour and a half of the game, as long as the busy hours last; from how much of it one is paid; how many points make it count. */
	public static final int SHIFT = 1_500, PAID_FROM = 500, COUNTS = 6;
	/** Seconds a street should have the way: less is a jolt, more and the others blow their horns. */
	public static final int LEAST = 6, MOST = 35, HORNS = 45;

	/** How a change came: too soon, in time, too late. */
	public enum Cambio {
		PRESTO, GIUSTO, TARDI
	}

	/** What a check finds. */
	public enum Controllo {
		IN_REGOLA, PERMESSO_SCADUTO, SENZA_PERMESSO, REVISIONE_SCADUTA, SOSTA_SCADUTA;

		public boolean regular() {
			return this == IN_REGOLA;
		}
	}

	private TurnoVigile() {
	}

	/**
	 * Which street goes with the officer turned so: true the main one, false the other. The one he has before and behind him waits. Near the diagonal the
	 * hand does not change ({@code now} stays), so that a small move of the shoulders does not open the other street.
	 *
	 * @param yaw    where he looks, as the game has it
	 * @param ax, az the way of the main street, of length one
	 */
	public static boolean mainGoes(double yaw, double ax, double az, boolean now) {
		double r = Math.toRadians(yaw), along = Math.abs(-Math.sin(r) * ax + Math.cos(r) * az);
		return along > 0.8 ? false : along < 0.6 ? true : now;
	}

	/** How a change is judged, by the seconds the street had the way. */
	public static Cambio judge(int seconds) {
		return seconds < LEAST ? Cambio.PRESTO : seconds > MOST ? Cambio.TARDI : Cambio.GIUSTO;
	}

	/** The points of a change: two in its time, one more with the whistle before it; none too soon or too late. */
	public static int points(Cambio c, boolean whistled) {
		return c == Cambio.GIUSTO ? whistled ? 3 : 2 : 0;
	}

	public static int grade(int shifts) {
		int g = 0;
		for (int at : GRADE_AT) {
			g += shifts >= at ? 1 : 0;
		}
		return g;
	}

	/** The pay of a shift: the hours, by the quarter, at the pay of the grade; nothing under half an hour. */
	public static long pay(int grade, int ticks) {
		return ticks < PAID_FROM ? 0 : Math.round(HOURLY[Math.min(grade, HOURLY.length - 1)] * Math.floor(Math.min(ticks, SHIFT) / 250.0) / 4.0);
	}

	/** Whether a shift counts for the career: long enough, and the crossing kept well or somebody checked. */
	public static boolean counts(int ticks, int points, int checks) {
		return ticks >= SHIFT / 2 && points + checks * 2 >= COUNTS;
	}

	/** Who may be sworn in: not one of the organisations, nor one the police are looking for. */
	public static boolean admitted(String faction, int heat) {
		return (faction == null || faction.isEmpty()) && heat <= 0;
	}

	/** What the papers of a car stopped say: in the restricted zone the permit counts too. The same car the same day gives the same answer. */
	public static Controllo papers(long car, long day, boolean zone) {
		int roll = (int) Math.floorMod(CityHash.mix(car ^ day * 0x9E3779B1L), 100L);
		if (zone && roll < 24) {
			return roll < 14 ? Controllo.PERMESSO_SCADUTO : Controllo.SENZA_PERMESSO;
		}
		return roll >= 94 ? Controllo.REVISIONE_SCADUTA : Controllo.IN_REGOLA;
	}

	/** What the ticket on the dashboard of a parked car says, at an hour of the blue stripes. */
	public static Controllo parked(long car, long hour, boolean paidHours) {
		return paidHours && Math.floorMod(CityHash.mix(car * 31 ^ hour * 0x9E3779B1L), 5L) == 0 ? Controllo.SOSTA_SCADUTA : Controllo.IN_REGOLA;
	}
}
