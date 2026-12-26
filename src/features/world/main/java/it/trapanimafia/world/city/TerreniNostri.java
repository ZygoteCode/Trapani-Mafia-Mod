package it.trapanimafia.world.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.Surface;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Fixture;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.CityFeatures.Tree;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The places of ours in the country that are on no map (phase 29 [AR-13, AR-15]): a piece of open ground beside a public road, with no house near it, where the game puts up something of its own. As the data are read the ground is cleared of
 * its trees and a lane goes from the road to the gate; what stands there is a plan of ours ({@code gen/monument}). Pure.
 */
public final class TerreniNostri {
	public enum Uso {
		/** The section where one shoots at paper. */
		TIRO,
		/** The field where one shoots at clays. */
		PIATTELLI
	}

	/** The references of what is added to the map: the ground, the lane. */
	private static final long TERRENO = -29_000_000L, VIALE = -29_100_000L;
	/** How wide the lane is, in decimetres; how far inside the gate it ends. */
	private static final int LARGA = 60, DENTRO = 14;

	/** A place: its frame, how many blocks it takes to the left and to the right of its gate, and how many beyond it. */
	public record Terreno(String id, String nome, Uso uso, String comune, Telaio telaio, int sinistra, int destra, int fondo) {
		/** Whether a column is in it. */
		public boolean dentro(int x, int z) {
			int u = telaio.u(x, z), v = telaio.v(x, z);
			return u >= -sinistra && u <= destra && v >= 0 && v <= fondo;
		}

		public Polygon2 forma() {
			int xa = telaio.x(-sinistra, 0), za = telaio.z(-sinistra, 0), xb = telaio.x(destra, fondo), zb = telaio.z(destra, fondo);
			int x0 = Math.min(xa, xb) * 10, x1 = (Math.max(xa, xb) + 1) * 10, z0 = Math.min(za, zb) * 10, z1 = (Math.max(za, zb) + 1) * 10;
			return new Polygon2(new int[][] {{x0, x1, x1, x0}}, new int[][] {{z0, z0, z1, z1}});
		}
	}

	private static volatile List<Terreno> terreni;

	private TerreniNostri() {
	}

	public static List<Terreno> tutti() {
		List<Terreno> known = terreni;
		if (known != null) {
			return known;
		}
		List<Terreno> out = new ArrayList<>();
		try (InputStream in = TerreniNostri.class.getResourceAsStream("/data/trapani_mafia/city/terreni_nostri.json")) {
			if (in != null) {
				for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("terreni")) {
					JsonObject o = e.getAsJsonObject();
					JsonArray gate = o.getAsJsonArray("varco");
					out.add(new Terreno(o.get("id").getAsString(), o.get("nome").getAsString(), Uso.valueOf(o.get("uso").getAsString().toUpperCase(Locale.ROOT)), o.get("comune").getAsString(),
							new Telaio(gate.get(0).getAsInt(), gate.get(1).getAsInt(), o.get("verso").getAsInt()), o.get("sinistra").getAsInt(), o.get("destra").getAsInt(), o.get("fondo").getAsInt()));
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return terreni = List.copyOf(out);
	}

	/** That of a use, or null. */
	public static Terreno di(Uso use) {
		return tutti().stream().filter(t -> t.uso == use).findFirst().orElse(null);
	}

	/** The one a column is in, or null. */
	public static Terreno qui(int x, int z) {
		for (Terreno t : tutti()) {
			if (t.dentro(x, z)) {
				return t;
			}
		}
		return null;
	}

	/** Clears the ground of those that are inside a dataset, and joins them to the road. */
	static void adatta(List<Road> roads, List<Area> areas, List<Barrier> barriers, List<Tree> trees, List<Fixture> fixtures, int minX, int minZ, int maxX, int maxZ) {
		List<Terreno> all = tutti();
		for (int k = 0; k < all.size(); k++) {
			Terreno t = all.get(k);
			int gx = t.telaio.gateX(), gz = t.telaio.gateZ();
			if (gx < minX || gx > maxX || gz < minZ || gz > maxZ) {
				continue;
			}
			areas.add(new Area(TERRENO - k, AreaKind.GRASS, t.forma(), -1, 0));
			trees.removeIf(o -> t.dentro(o.blockX(), o.blockZ()));
			fixtures.removeIf(o -> t.dentro(o.blockX(), o.blockZ()));
			barriers.removeIf(o -> o.kind() != BarrierKind.STREAM && tocca(t, o.line()));
			double[] street = ZoneMilitari.strada(roads, gx * 10.0 + 5, gz * 10.0 + 5);
			if (street != null) {
				roads.add(new Road(VIALE - k, RoadKind.SERVICE, new Polyline2(new int[] {t.telaio.x(0, DENTRO) * 10 + 5, gx * 10 + 5, (int) street[0]}, new int[] {t.telaio.z(0, DENTRO) * 10 + 5, gz * 10 + 5, (int) street[1]}), LARGA, Surface.ASPHALT, -1, 0,
						0));
			}
		}
	}

	private static boolean tocca(Terreno t, Polyline2 l) {
		for (int k = 0; k < l.size(); k++) {
			if (t.dentro(Math.floorDiv(l.x(k), 10), Math.floorDiv(l.z(k), 10))) {
				return true;
			}
		}
		return false;
	}
}
