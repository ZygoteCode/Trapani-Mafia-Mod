package it.trapanimafia.world.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Fixture;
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
 * its trees; what stands there, with the lane from the road to the gate, is a plan of ours ({@code gen/monument}); those where one shoots only where the module of weapons is on ({@link TrapaniConfig#armi}). Pure.
 */
public final class TerreniNostri {
	public enum Uso {
		/** The section where one shoots at paper. */
		TIRO,
		/** The field where one shoots at clays. */
		PIATTELLI,
		/** The house in the country where one stays for some time, to get well (phase 30 [DD-21]). */
		COMUNITA,
		/** The public service for the addictions, on a plot of the avenue that the map leaves empty (phase 30 [DD-18]). */
		SERVIZIO
	}

	/** The reference of what is added to the map: the ground. */
	private static final long TERRENO = -29_000_000L;
	/** Half the width of a lane, in blocks. */
	public static final int MEZZO_VIALE = 3;

	/** A place: its frame, how many blocks it takes to the left and to the right of its gate, and how many beyond it; how many there are before it, up to the road. */
	public record Terreno(String id, String nome, Uso uso, String comune, Telaio telaio, int sinistra, int destra, int fondo, int viale) {
		/** Whether a column is of the lane that goes to its gate. */
		public boolean viale(int x, int z) {
			int v = telaio.v(x, z);
			return v < 0 && v >= -viale && Math.abs(telaio.u(x, z)) <= MEZZO_VIALE;
		}

		/** Whether a column is in it. */
		public boolean dentro(int x, int z) {
			int u = telaio.u(x, z), v = telaio.v(x, z);
			return u >= -sinistra && u <= destra && v >= 0 && v <= fondo;
		}

		/** The rectangle of all of it, with its lane. */
		public Polygon2 tutto() {
			return rettangolo(-viale);
		}

		public Polygon2 forma() {
			return rettangolo(0);
		}

		private Polygon2 rettangolo(int from) {
			int xa = telaio.x(-sinistra, from), za = telaio.z(-sinistra, from), xb = telaio.x(destra, fondo), zb = telaio.z(destra, fondo);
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
							new Telaio(gate.get(0).getAsInt(), gate.get(1).getAsInt(), o.get("verso").getAsInt()), o.get("sinistra").getAsInt(), o.get("destra").getAsInt(), o.get("fondo").getAsInt(), o.get("viale").getAsInt()));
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

	/** Clears the ground of those that are inside a dataset. */
	static void adatta(List<Area> areas, List<Barrier> barriers, List<Tree> trees, List<Fixture> fixtures, int minX, int minZ, int maxX, int maxZ) {
		List<Terreno> all = tutti();
		for (int k = 0; k < all.size(); k++) {
			Terreno t = all.get(k);
			int gx = t.telaio.gateX(), gz = t.telaio.gateZ();
			if (gx < minX || gx > maxX || gz < minZ || gz > maxZ) {
				continue;
			}
			areas.add(new Area(TERRENO - k, AreaKind.GRASS, t.forma(), -1, 0));
			trees.removeIf(o -> t.dentro(o.blockX(), o.blockZ()) || t.viale(o.blockX(), o.blockZ()));
			fixtures.removeIf(o -> t.dentro(o.blockX(), o.blockZ()) || t.viale(o.blockX(), o.blockZ()));
			barriers.removeIf(o -> o.kind() != BarrierKind.STREAM && tocca(t, o.line()));
		}
	}

	private static boolean tocca(Terreno t, Polyline2 l) {
		for (int k = 0; k < l.size(); k++) {
			int x = Math.floorDiv(l.x(k), 10), z = Math.floorDiv(l.z(k), 10);
			if (t.dentro(x, z) || t.viale(x, z)) {
				return true;
			}
		}
		return false;
	}
}
