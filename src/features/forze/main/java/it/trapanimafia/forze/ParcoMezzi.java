package it.trapanimafia.forze;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.gen.monument.ZonaMilitare;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Which vehicles there are and who may have which (phase 28 [FA-41]): those under the shed of the training ground, each in its bay, and those one sees in the yards, that nobody drives but who has to. By rank, and for the two heavy ones
 * also by whether one has learned to drive them. The list is in {@code data/trapani_mafia/forze/mezzi.json}. Pure.
 */
public final class ParcoMezzi {
	/** What one has learned to drive; a bit each on who plays ({@link Patentini}). */
	public enum Patentino {
		RUOTE, CINGOLI;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		int bit() {
			return 1 << ordinal();
		}

		static Patentino di(String id) {
			for (Patentino p : values()) {
				if (p.id().equals(id)) {
					return p;
				}
			}
			return null;
		}
	}

	/** Why somebody may not have a vehicle, or that they may. */
	public enum Esito {
		SI, GRADO, PATENTINO, SCUOLA
	}

	/**
	 * One of the shed.
	 *
	 * @param baia      which bay, from the left
	 * @param grado     the least rank
	 * @param patentino what one must have learned, or null
	 * @param scuola    what one learns on it, for who has not learned it yet, or null: it is given for the trial and for nothing else
	 */
	public record Mezzo(String id, VehicleType tipo, int livrea, int baia, int grado, Patentino patentino, Patentino scuola) {
	}

	/** One that stands in a yard, or goes in the column: its bay there. */
	public record Fermo(VehicleType tipo, int livrea, int baia) {
	}

	/** What it takes to try for a licence. */
	public record Requisito(int grado, Patentino prima) {
	}

	/** The column of the week: the day, when it gathers and when it sets off, how fast it goes in blocks a tick, how far one is from the next, by which way, to which barracks, who is in it, where somebody stops the cars and where people wave: how far along. */
	public record Settimana(int giorno, double raduno, double parte, double passo, double distanza, List<String> via, String arrivo, List<Fermo> mezzi, double[] incroci, double[] saluti) {
	}

	private record Dati(List<Mezzo> parco, Map<String, List<Fermo>> cortili, Map<Patentino, Requisito> requisiti, int libera, Settimana colonna) {
	}

	/** The middle of the vehicle in a bay of a yard, by its columns; that of a bay of the training ground is in its plan. */
	static final double CORTILE_U = -21.8, CORTILE_V = 1.8;
	private static Dati dati;

	private ParcoMezzi() {
	}

	private static VehicleType tipo(JsonObject o) {
		return VehicleType.valueOf(o.get("tipo").getAsString().toUpperCase(Locale.ROOT));
	}

	private static List<Fermo> fermi(Iterable<JsonElement> a) {
		List<Fermo> out = new ArrayList<>();
		for (JsonElement e : a) {
			JsonObject o = e.getAsJsonObject();
			out.add(new Fermo(tipo(o), o.get("livrea").getAsInt(), o.get("baia").getAsInt()));
		}
		return List.copyOf(out);
	}

	private static double[] numeri(Iterable<JsonElement> a) {
		List<Double> out = new ArrayList<>();
		a.forEach(e -> out.add(e.getAsDouble()));
		return out.stream().mapToDouble(Double::doubleValue).toArray();
	}

	private static synchronized Dati dati() {
		if (dati == null) {
			try (InputStream in = ParcoMezzi.class.getResourceAsStream("/data/trapani_mafia/forze/mezzi.json")) {
				JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				List<Mezzo> park = new ArrayList<>();
				for (JsonElement e : all.getAsJsonArray("parco")) {
					JsonObject o = e.getAsJsonObject();
					park.add(new Mezzo(o.get("id").getAsString(), tipo(o), o.get("livrea").getAsInt(), o.get("baia").getAsInt(), o.get("grado").getAsInt(), o.has("patentino") ? Patentino.di(o.get("patentino").getAsString()) : null,
							o.has("scuola") ? Patentino.di(o.get("scuola").getAsString()) : null));
				}
				Map<String, List<Fermo>> yards = new LinkedHashMap<>();
				all.getAsJsonObject("cortili").entrySet().forEach(e -> yards.put(e.getKey(), fermi(e.getValue().getAsJsonArray())));
				Map<Patentino, Requisito> asks = new LinkedHashMap<>();
				for (JsonElement e : all.getAsJsonArray("patentini")) {
					JsonObject o = e.getAsJsonObject();
					asks.put(Patentino.di(o.get("id").getAsString()), new Requisito(o.get("grado").getAsInt(), o.has("prima") ? Patentino.di(o.get("prima").getAsString()) : null));
				}
				JsonObject c = all.getAsJsonObject("colonna");
				List<String> way = new ArrayList<>();
				c.getAsJsonArray("via").forEach(e -> way.add(e.getAsString()));
				dati = new Dati(List.copyOf(park), yards, asks, all.get("guida_libera").getAsInt(), new Settimana(c.get("giorno").getAsInt(), c.get("raduno").getAsDouble(), c.get("parte").getAsDouble(), c.get("passo_kmh").getAsDouble() / 3.6 / 20,
						c.get("distanza").getAsDouble(), List.copyOf(way), c.get("arrivo").getAsString(), fermi(c.getAsJsonArray("mezzi")), numeri(c.getAsJsonArray("incroci")), numeri(c.getAsJsonArray("saluti"))));
			} catch (IOException | NullPointerException e) {
				throw new IllegalStateException("forze/mezzi.json", e);
			}
		}
		return dati;
	}

	/** Those of the shed, in the order of the bays. */
	public static List<Mezzo> parco() {
		return dati().parco;
	}

	public static Mezzo di(String id) {
		return parco().stream().filter(m -> m.id.equals(id)).findFirst().orElse(null);
	}

	/** Those of a yard. */
	public static List<Fermo> cortile(String zone) {
		return dati().cortili.getOrDefault(zone, List.of());
	}

	public static Settimana settimana() {
		return dati().colonna;
	}

	/** How many ticks one may have a vehicle for, to drive about. */
	static int libera() {
		return dati().libera;
	}

	/** Whether somebody of a rank, who has learned so much, may take a vehicle to drive about. */
	public static Esito puo(Mezzo m, int rank, int learned) {
		return m.scuola != null ? Esito.SCUOLA : rank < m.grado ? Esito.GRADO : m.patentino != null && (learned & m.patentino.bit()) == 0 ? Esito.PATENTINO : Esito.SI;
	}

	/** Whether somebody may try for a licence they have not got. */
	public static Esito prova(Patentino what, int rank, int learned) {
		Requisito r = dati().requisiti.get(what);
		return (learned & what.bit()) != 0 ? Esito.SCUOLA : rank < r.grado ? Esito.GRADO : r.prima != null && (learned & r.prima.bit()) == 0 ? Esito.PATENTINO : Esito.SI;
	}

	static int gradoPer(Patentino what) {
		return dati().requisiti.get(what).grado;
	}

	/** The one of the shed on which something is learned. */
	static Mezzo scuola(Patentino what) {
		return parco().stream().filter(m -> m.scuola == what).findFirst().orElseThrow();
	}

	// ------------------------------------------------------------------ where they stand

	/** Where one of the shed stands: {x, y, z, yaw}. */
	public static double[] posto(Mezzo m) {
		double u = CampoManovra.BAIE[m.baia] - 0.5;
		return new double[] {Terrequiete.x(u, CampoManovra.BAIA_V), Terrequiete.livello(), Terrequiete.z(u, CampoManovra.BAIA_V), Terrequiete.yaw(0, 1)};
	}

	/** Where one of a yard stands, its nose out of the shed: {x, y, z, yaw}. */
	public static double[] posto(Zona zone, Fermo m) {
		double u = CORTILE_U, v = ZonaMilitare.BAIE[m.baia] + CORTILE_V;
		double x = zone.x(0, 0) + 0.5 + (zone.x(1, 0) - zone.x(0, 0)) * u + (zone.x(0, 1) - zone.x(0, 0)) * v, z = zone.z(0, 0) + 0.5 + (zone.z(1, 0) - zone.z(0, 0)) * u + (zone.z(0, 1) - zone.z(0, 0)) * v;
		return new double[] {x, it.trapanimafia.world.CityTerrain.standY(zone.varco()[0], zone.varco()[1]), z, zone.yaw(1)};
	}

	/** The yards with something in them. */
	static List<Zona> cortili() {
		return dati().cortili.keySet().stream().map(ZoneMilitari::di).toList();
	}
}
