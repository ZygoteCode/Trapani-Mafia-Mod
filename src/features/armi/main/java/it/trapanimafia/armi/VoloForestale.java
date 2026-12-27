package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * The helicopter of the foresters (phase 29 [AR-44]): in the season, on a morning out of three, it goes round a point of the country and says what it has seen, and on which side. It looks and nothing else: who goes there are people,
 * on foot. Which days, where, in which words: pure.
 */
final class VoloForestale {
	/** What there is to see from up there; the last two are nobody's fault. */
	enum Visto {
		RETE("rete_frodo", 3), CAPANNO("capanno_frodo", 2), TRACCE("tracce_frodo", 2), VERDURA(null, 2), NIENTE(null, 2);

		/** The piece that stands there, or null; how often it is that. */
		final String pezzo;
		private final int spesso;

		Visto(String piece, int often) {
			pezzo = piece;
			spesso = often;
		}

		String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** How many blocks it is wide. */
		int largo() {
			return this == RETE || this == CAPANNO ? 3 : 1;
		}
	}

	/** On which side something is, from the north round to the right. */
	private static final String[] VERSI = {"nord", "nord_est", "est", "sud_est", "sud", "sud_ovest", "ovest", "nord_ovest"};
	/** What can be made out from up there of somebody with a gun in their hands: where they are and which day it is, not which papers they have. */
	private static final Set<String> DA_LASSU = Set.of("riserva", "stagione", "sospesa", "giorno");

	private VoloForestale() {
	}

	private static JsonObject dati() {
		return Dati.leggi("vigilanza").getAsJsonObject("elicottero");
	}

	static double d(String what) {
		return dati().get(what).getAsDouble();
	}

	static int n(String what) {
		return dati().get(what).getAsInt();
	}

	/** Whether it goes out on a day: in the season, one morning out of three, on the days of silence too; never when one remembers. */
	static boolean vola(long day) {
		return Calendario.stagione(day) && !Ricordi.chiuso(day) && !CityCalendar.solemn(day) && Math.floorMod(CityHash.mix(day * 91 + 44), (long) n("uno_su")) == 0;
	}

	/** At what hour. */
	static double ora(long day) {
		return d("dalle") + (d("alle") - d("dalle")) * Math.floorMod(CityHash.mix(day * 57 + 9), 100L) / 100.0;
	}

	static Visto visto(long seed) {
		int all = 0;
		for (Visto v : Visto.values()) {
			all += v.spesso;
		}
		int k = (int) Math.floorMod(CityHash.mix(seed ^ 0x44AL), (long) all);
		for (Visto v : Visto.values()) {
			k -= v.spesso;
			if (k < 0) {
				return v;
			}
		}
		return Visto.NIENTE;
	}

	/** The point it goes round, for somebody who is at (px, pz): far enough to have to walk there, near enough to see where it is; null where the ground is not good. */
	static int[] posto(long seed, double px, double pz, Altri.Terreno land) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(seed));
		double near = d("vicino"), far = d("lontano");
		for (int k = 0; k < 12; k++) {
			double a = rng.nextDouble() * Math.PI * 2, r = near + 1 + rng.nextDouble() * (far - near - 2);
			int x = (int) Math.floor(px + r * Math.cos(a)), z = (int) Math.floor(pz + r * Math.sin(a));
			if (land.buono(x, z)) {
				return new int[] {x, z};
			}
		}
		return null;
	}

	/** Which side something is on: the end of a key. */
	static String verso(double dx, double dz) {
		return VERSI[Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4)), 8)];
	}

	/** How far, as one says it over the radio: in tens. */
	static int passi(double blocks) {
		return Math.max(10, (int) Math.round(blocks / 10) * 10);
	}

	/** What they see of somebody from up there: nothing, as long as the gun is in its case. */
	static Set<String> male(Zone.Che where, Calendario.Perche day, boolean out) {
		Set<String> wrong = new LinkedHashSet<>();
		Reati.esamina(new Reati.Quadro(true, true, true, true, where, day, true, true, out, 0, 0)).stream().map(Reati.Voce::male).filter(DA_LASSU::contains).forEach(wrong::add);
		return wrong;
	}
}
