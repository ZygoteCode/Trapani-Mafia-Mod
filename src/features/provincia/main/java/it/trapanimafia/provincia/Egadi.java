package it.trapanimafia.provincia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The sea of the Egadi as the law divides it (phase 20 [NC3-120]): the limits are those of the decree of 27 December 1991, with their coordinates, in egadi.json; what one may do with a rod is
 * article 25 of the regulation of 2010. In zone A nobody fishes; in zone B whoever lives on the islands or has a house there, with the permit; in the rest, with the permit, three kilos a day.
 * The decree of 1993 that parts zone D from zone C was not found: here the two are one. Pure.
 */
public final class Egadi {
	public enum Zona {
		FUORI, A, B, RESTO;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What the rule says to whoever is about to cast. */
	public enum Esito {
		LIBERA, ZONA_A, SENZA_PERMESSO, NON_RESIDENTE, BASTA
	}

	/** What one may take home in a day, in grams; a single fish that weighs more is forgiven. */
	public static final int AL_GIORNO = 3_000;

	private static volatile List<double[]> perimetro, a, b;

	private Egadi() {
	}

	private static void carica() {
		if (perimetro != null) {
			return;
		}
		try (var in = new InputStreamReader(Egadi.class.getResourceAsStream("/data/trapani_mafia/provincia/egadi.json"), StandardCharsets.UTF_8)) {
			JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
			a = anelli(all.getAsJsonObject("a"));
			b = anelli(all.getAsJsonObject("b"));
			perimetro = List.of(anello(all.getAsJsonArray("perimetro")));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static List<double[]> anelli(JsonObject all) {
		List<double[]> out = new ArrayList<>();
		for (var e : all.entrySet()) {
			out.add(anello(e.getValue().getAsJsonArray()));
		}
		return List.copyOf(out);
	}

	private static double[] anello(JsonArray points) {
		double[] out = new double[2 * points.size()];
		int i = 0;
		for (JsonElement e : points) {
			JsonArray p = e.getAsJsonArray();
			double[] at = TrapaniGrid.toBlock(p.get(0).getAsInt() + p.get(1).getAsInt() / 60.0 + p.get(2).getAsInt() / 3600.0, p.get(3).getAsInt() + p.get(4).getAsInt() / 60.0 + p.get(5).getAsInt() / 3600.0);
			out[i++] = at[0];
			out[i++] = at[1];
		}
		return out;
	}

	private static boolean dentro(List<double[]> rings, double x, double z) {
		for (double[] r : rings) {
			boolean in = false;
			for (int i = 0, j = r.length - 2; i < r.length; j = i, i += 2) {
				if (r[i + 1] > z != r[j + 1] > z && x < (r[j] - r[i]) * (z - r[i + 1]) / (r[j + 1] - r[i + 1]) + r[i]) {
					in = !in;
				}
			}
			if (in) {
				return true;
			}
		}
		return false;
	}

	/** The zone a point is in, in blocks; the land of the islands counts as the sea before it. */
	public static Zona di(double x, double z) {
		carica();
		return !dentro(perimetro, x, z) ? Zona.FUORI : dentro(a, x, z) ? Zona.A : dentro(b, x, z) ? Zona.B : Zona.RESTO;
	}

	/**
	 * What the rule says.
	 *
	 * @param permit  whether one has a permit that is still good
	 * @param islander whether one lives in the comune of Favignana or has a house there
	 * @param grams   what one has already taken today
	 */
	public static Esito canna(Zona where, boolean permit, boolean islander, int grams) {
		return switch (where) {
			case FUORI -> Esito.LIBERA;
			case A -> Esito.ZONA_A;
			case B, RESTO -> !permit ? Esito.SENZA_PERMESSO : where == Zona.B && !islander ? Esito.NON_RESIDENTE : grams >= AL_GIORNO ? Esito.BASTA : Esito.LIBERA;
		};
	}

	/** What a fish weighs, in grams: most are for the pan, one in forty is a story for the bar. */
	public static int peso(long seed) {
		double r = Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(seed), 10_000L) / 10_000.0;
		return r > 0.975 ? (int) (1_800 + (r - 0.975) * 72_000) : (int) (120 + 900 * r * r * r + 160 * r);
	}
}
