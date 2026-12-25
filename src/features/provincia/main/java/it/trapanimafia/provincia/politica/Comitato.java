package it.trapanimafia.provincia.politica;

import java.util.TreeSet;

/**
 * The committee of a quarter (phase 24 [PE-36]): some chairs in a circle on a Tuesday evening, somebody who presides, one thing they want. It is as strong as what is done together: a feast, a square
 * swept, a letter with many names. When it is strong enough the council listens; when nobody comes, it fades. Saved with the province, as its fields. Pure.
 */
public final class Comitato {
	/** The evening they meet, Tuesday, and the hours; how strong a committee has to be to write, and to be listened to. */
	public static final int GIORNO = 1, SCRIVE = 40, ASCOLTATO = 70;
	public static final double DALLE = 19, ALLE = 20.75;
	/** What a week without anybody takes away; what each thing done adds. */
	private static final double CALO = 0.9;
	public static final int FESTA = 14, PULIZIA = 16, PRESENZA = 7, LETTERA = -12;
	/** What a feast of the street costs who offers it, in cents. */
	public static final long SPESA = 4_500;

	/** Which quarter, by the place of the town it meets at; what it wants, by the number of the theme; how strong it is. */
	public int dove, tema;
	public double forza = 22;
	/** The last week something was done, so that it is once a week for each player: "player/what/week". */
	public TreeSet<String> fatto = new TreeSet<>();
	public TreeSet<String> iscritti = new TreeSet<>();

	public static Comitato nuovo(int where, int theme) {
		Comitato c = new Comitato();
		c.dove = where;
		c.tema = theme;
		return c;
	}

	public void avanza() {
		forza = Math.max(8, forza - CALO);
	}

	/** Something done for it by somebody, once a week each. @return whether it counted */
	public boolean fa(String who, String what, long day, int much) {
		long week = Math.floorDiv(day, 7L);
		fatto.removeIf(f -> Long.parseLong(f.substring(f.lastIndexOf('/') + 1)) < week);
		if (!fatto.add(who + "/" + what + "/" + week)) {
			return false;
		}
		forza = Math.clamp(forza + much, 0, 100);
		return true;
	}

	/** Whether somebody has already done something this week. */
	public boolean gia(String who, String what, long day) {
		return fatto.contains(who + "/" + what + "/" + Math.floorDiv(day, 7L));
	}

	/** The council listens: it takes strength to be listened to again. */
	public boolean ascolta() {
		if (forza < ASCOLTATO) {
			return false;
		}
		forza -= 45;
		return true;
	}
}
