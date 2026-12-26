package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import it.trapanimafia.armi.Uscite.Terreno;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The rules of a drive in a team (phase 29 [AR-27]): six people at least and thirty-five at the most, written down by the evening before because the Region has to know; the register signed before dawn, everybody in orange; each to their post, with
 * the gun open; nobody lets go before the horn nor after it, nor outside the two ribbons, and nobody leaves their post. Pure.
 */
final class Battuta {
	/** What part of the morning it is. */
	enum Fase {
		PRIMA, RITROVO, SCHIERATI, BRACCATA, SALUTI, FINITA;

		/** While it is dangerous to be anywhere else. */
		boolean corno() {
			return this == BRACCATA;
		}
	}

	/** What the leader has to say to somebody. */
	enum Esito {
		BENE, RICHIAMO, VIA
	}

	/** Something that comes through: when, from where along the far side to where along the line, how many together. */
	record Corsa(double ora, double da, double a, int quanti) {
	}

	static final int MINIMO, MASSIMO, POSTE, PASSO;
	static final double SETTORE, RITROVO, FIRME, INIZIO, FINE, SALUTI;
	/** How far out in front what is driven starts, how far behind the line it goes; how far from one's stake one may be, for how many seconds one may be farther. */
	static final double LONTANO = 104, OLTRE = 60, POSTO = 5, RIENTRA = 10;

	static {
		JsonObject b = Dati.leggi("uscite").getAsJsonObject("battuta");
		MINIMO = b.get("minimo").getAsInt();
		MASSIMO = b.get("massimo").getAsInt();
		POSTE = b.get("poste").getAsInt();
		PASSO = b.get("passo").getAsInt();
		SETTORE = b.get("settore").getAsDouble();
		RITROVO = b.get("ritrovo").getAsDouble();
		FIRME = b.get("firme").getAsDouble();
		INIZIO = b.get("inizio").getAsDouble();
		FINE = b.get("fine").getAsDouble();
		SALUTI = b.get("saluti").getAsDouble();
	}

	private Battuta() {
	}

	static Fase fase(double hour) {
		return hour < RITROVO ? Fase.PRIMA : hour < FIRME ? Fase.RITROVO : hour < INIZIO ? Fase.SCHIERATI : hour < FINE ? Fase.BRACCATA : hour < SALUTI ? Fase.SALUTI : Fase.FINITA;
	}

	/** How many are written down besides who plays; always enough, and always room for one more. */
	static int iscritti(long day) {
		return MINIMO + 5 + (int) Math.floorMod(CityHash.mix(day * 0x29A27L), (long) (MASSIMO - MINIMO - 9));
	}

	/** Which post somebody is given: near the middle, never the one behind which the leader stands. */
	static int posta(UUID who, long day) {
		return new int[] {-2, -1, 1, 2}[(int) Math.floorMod(CityHash.mix(who.getLeastSignificantBits() ^ day), 4L)];
	}

	/** Where a post is: its column, from one end of the line to the other as -4 to 4. */
	static int[] dove(Terreno t, int post) {
		return new int[] {(int) Math.floor(t.px(post * PASSO, 0)), (int) Math.floor(t.pz(post * PASSO, 0))};
	}

	/** The two poles with the ribbons of a post, a few steps in front of it: nobody aims beyond them. */
	static int[][] nastri(Terreno t, int post) {
		double a = Math.toRadians(SETTORE), r = 7;
		return new int[][] {{(int) Math.floor(t.px(post * PASSO - r * Math.sin(a), r * Math.cos(a))), (int) Math.floor(t.pz(post * PASSO - r * Math.sin(a), r * Math.cos(a)))},
				{(int) Math.floor(t.px(post * PASSO + r * Math.sin(a), r * Math.cos(a))), (int) Math.floor(t.pz(post * PASSO + r * Math.sin(a), r * Math.cos(a)))}};
	}

	/** Whether a way one looks is between the two ribbons, with a finger's breadth to spare. */
	static boolean settore(Terreno t, double lookX, double lookZ) {
		double n = Math.hypot(lookX, lookZ), forward = (lookZ * t.ux() - lookX * t.uz()) / Math.max(1e-6, n);
		return n > 0.05 && forward >= Math.cos(Math.toRadians(SETTORE + 3));
	}

	/** Somebody has let go: whether it was the time, the place and the way for it. */
	static Esito sparo(Fase f, boolean arc, boolean atPost) {
		return f.corno() && arc && atPost ? Esito.BENE : Esito.VIA;
	}

	/** Somebody is away from their stake: called back once, then sent home. */
	static Esito posto(Fase f, double away, double seconds) {
		return !f.corno() || away <= POSTO ? Esito.BENE : seconds <= RIENTRA ? Esito.RICHIAMO : Esito.VIA;
	}

	/** What comes through on a day: three times, and most of it towards who plays, or there would be nothing to see. Each goes between two posts, never over one. */
	static List<Corsa> corse(long day, int post, boolean boar) {
		List<Corsa> out = new ArrayList<>();
		for (int k = 0; k < 3; k++) {
			long h = CityHash.mix(day * 977 + k * 31L + post);
			double gap = (post + (Math.floorMod(h, 2L) == 0 ? 0.5 : -0.5)) * PASSO + (Math.floorMod(h >>> 8, 13L) - 6);
			if (k == 1) {
				gap += Math.floorMod(h >>> 16, 2L) == 0 ? PASSO : -PASSO; // the middle one is the neighbour's
			}
			out.add(new Corsa(INIZIO + 0.45 + 0.6 * k, gap + Math.floorMod(h >>> 20, 41L) - 20, gap, boar ? 2 + (int) Math.floorMod(h >>> 28, 3L) : 1));
		}
		return out;
	}

	/** How many the others have taken by the end: nobody goes home with nothing every time, nor with everything. */
	static int altri(long day) {
		return (int) Math.floorMod(CityHash.mix(day * 0x51A3L), 3L);
	}

	/** How many parcels are for each, when so many boars are to be shared by so many people. */
	static int parte(int boars) {
		return boars <= 0 ? 0 : boars == 1 ? 1 : 2;
	}
}
