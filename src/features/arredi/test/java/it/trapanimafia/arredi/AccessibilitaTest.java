package it.trapanimafia.arredi;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.gen.monument.Monument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every door of the city, reached on foot from a street (phase 14 [NC-9, NC-10]): the houses, the churches, the stops, without the game. With {@code TRAPANI_PORTE=tutte} the whole region, some minutes, and
 * the report in reports/accessibilita; otherwise a few quarters.
 */
class AccessibilitaTest {
	private static final int TILE = 128, MARGIN = 32, MIN = -64;
	private static PalettedContainerFactory containers;

	private record Meta(String kind, String what, int x, int z, int y, int building, int lot) {
	}

	/** The cells of the yards that will have a gate; the doors that give on them: {osm, lot}. */
	private static final java.util.Set<String> APERTI = java.util.concurrent.ConcurrentHashMap.newKeySet();
	private static final List<long[]> CORTILI = Collections.synchronizedList(new ArrayList<>());
	/** Where a wall or a fence has to have a gate, or a yard, a garden, a cemetery stays shut: {x, z} of the column in the middle. */
	private static final java.util.Set<String> VARCHI = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/** Doors that open on a yard nobody can come into, and where the same house gives on a street: {osm, lot, door x, z, new x, z}. */
	private static final List<long[]> SPOSTATE = Collections.synchronizedList(new ArrayList<>());

	private record Esito(Meta meta, String how) {
	}

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
	}

	/** How high one stands on a state (0 for none), and whether one walks through it. */
	private record Corpo(float top, boolean free) {
	}

	private static final Map<BlockState, Corpo> CORPI = new ConcurrentHashMap<>();

	private static Corpo corpo(BlockState s) {
		return CORPI.computeIfAbsent(s, b -> {
			if (b.getBlock() instanceof DoorBlock || b.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock || b.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock) {
				return new Corpo(0, true); // one opens it
			}
			VoxelShape shape = b.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			if (shape.isEmpty()) {
				return new Corpo(0, true);
			}
			// what is thin and leaves half of the cell free is no wall: one goes round it
			boolean slim = shape.toAabbs().stream().mapToDouble(a -> a.getXsize() * a.getZsize()).sum() < 0.36;
			return new Corpo((float) shape.max(Direction.Axis.Y), slim);
		});
	}

	@Test
	void everyDoorFromTheStreet() throws Exception {
		boolean all = "tutte".equals(System.getenv("TRAPANI_PORTE"));
		CityRepository.Loaded city = CityRepository.get();
		CityData d = city.data();
		Map<Long, List<Meta>> tiles = new TreeMap<>();
		int lots = 0;
		for (int b = 0; b < d.buildings().size(); b++) {
			Building q = d.buildings().get(b);
			Monument own = Monument.ofBuilding(d, b);
			if (own != null && own.index() != b) {
				continue;
			}
			for (int l = 0; l < q.lots().size(); l++) {
				Lot lot = q.lots().get(l);
				if (lot.doorX() == Integer.MIN_VALUE) {
					continue;
				}
				int[] out = CityTerrain.doorSide(d, city.index(), lot.doorX(), lot.doorZ());
				if (out == null) {
					continue; // between two houses: no street before it
				}
				lots++;
				add(tiles, new Meta(q.kind().isReligious() ? "chiesa" : own != null ? "monumento" : "casa", q.osmRef() + "/" + l, out[0], out[1], CityTerrain.streetY(out[0], out[1]), b, l));
			}
		}
		for (Poi p : d.pois()) {
			if (p.kind() == PoiKind.BUS_STOP || p.kind() == PoiKind.MEMORIAL) {
				CityLocator.StreetHit hit = CityLocator.nearestStreet(city, p.blockX(), p.blockZ(), 40);
				if (hit != null) {
					add(tiles, new Meta(p.kind() == PoiKind.BUS_STOP ? "fermata" : "memoria", d.string(p.name()), p.blockX(), p.blockZ(), CityTerrain.streetY(p.blockX(), p.blockZ()), -1, 0));
				}
			}
		}
		List<Long> keys = new ArrayList<>(tiles.keySet());
		if (!all) { // the old town, the new one, Erice
			keys.removeIf(k -> {
				int x = (int) (k >> 32) * TILE, z = (int) (long) k * TILE;
				return !(x >= -512 && x < 128 && z >= 0 && z < 256 || x >= 2048 && x < 2432 && z >= -640 && z < -384 || x >= 6272 && x < 6656 && z >= -2176 && z < -1920);
			});
		}
		List<Esito> done = Collections.synchronizedList(new ArrayList<>());
		keys.parallelStream().forEach(k -> tile(city, (int) (k >> 32) * TILE, (int) (long) k * TILE, tiles.get(k), done));
		conta(done, all, lots, "porte", "La città generata");
	}

	/** The same round the squares of the towns of the province, a quarter of a kilometre each way ({@code TRAPANI_PORTE=provincia}); otherwise in one of them. */
	@Test
	void theSquaresOfTheProvince() throws Exception {
		boolean all = "provincia".equals(System.getenv("TRAPANI_PORTE"));
		Map<Long, List<Meta>> tiles = new TreeMap<>();
		Map<Meta, CityRepository.Loaded> maps = new java.util.IdentityHashMap<>();
		int lots = 0;
		for (var c : it.trapanimafia.core.provincia.Comuni.all()) {
			if (c.id().equals("trapani") || !all && !c.id().equals("salemi")) {
				continue;
			}
			int[] mid = it.trapanimafia.provincia.Piazze.centro(c.id());
			int reach = all ? 256 : 96;
			CityRepository.Loaded city = CityRepository.at(mid[0], mid[1]);
			if (city == null) {
				continue;
			}
			CityData d = city.data();
			for (int b : city.index().buildings(mid[0] - reach, mid[1] - reach, mid[0] + reach, mid[1] + reach)) {
				Building q = d.buildings().get(b);
				Monument own = Monument.ofBuilding(d, b);
				if (own != null && own.index() != b) {
					continue;
				}
				for (int l = 0; l < q.lots().size(); l++) {
					Lot lot = q.lots().get(l);
					int[] out = lot.doorX() == Integer.MIN_VALUE ? null : CityTerrain.doorSide(d, city.index(), lot.doorX(), lot.doorZ());
					if (out == null || Math.abs(out[0] - mid[0]) > reach || Math.abs(out[1] - mid[1]) > reach) {
						continue;
					}
					lots++;
					Meta m = new Meta(q.kind().isReligious() ? "chiesa" : own != null ? "monumento" : "casa", q.osmRef() + "/" + l, out[0], out[1], CityTerrain.streetY(out[0], out[1]), b, l);
					add(tiles, m);
					maps.put(m, city);
				}
			}
		}
		List<Esito> done = Collections.synchronizedList(new ArrayList<>());
		new ArrayList<>(tiles.keySet()).parallelStream().forEach(k -> {
			int tx = (int) (k >> 32) * TILE, tz = (int) (long) k * TILE;
			Map<CityRepository.Loaded, List<Meta>> of = new HashMap<>(); // where two squares of the map meet
			tiles.get(k).forEach(m -> of.computeIfAbsent(maps.get(m), q -> new ArrayList<>()).add(m));
			of.forEach((city, metas) -> tile(city, tx, tz, metas, done));
		});
		conta(done, all, lots, "porte-provincia", "Le case intorno alle piazze dei comuni della provincia, un quarto di chilometro per parte");
	}

	/** Every door of the province ({@code TRAPANI_PORTE=intera}, some twenty minutes): square after square, so that no more than one map is open at a time. */
	@Test
	void theWholeProvince() throws Exception {
		if (!"intera".equals(System.getenv("TRAPANI_PORTE"))) {
			return;
		}
		List<Esito> done = Collections.synchronizedList(new ArrayList<>());
		int lots = 0;
		for (int r = -14; r <= 14; r++) {
			for (int c = -14; c <= 14; c++) {
				CityRepository.Loaded city = CityRepository.square(c, r);
				if (city == null) {
					continue;
				}
				CityData d = city.data();
				int x0 = c * CityRepository.SIDE, z0 = r * CityRepository.SIDE, x1 = x0 + CityRepository.SIDE, z1 = z0 + CityRepository.SIDE;
				Map<Long, List<Meta>> tiles = new TreeMap<>();
				for (int b = 0; b < d.buildings().size(); b++) {
					Building q = d.buildings().get(b);
					Monument own = Monument.ofBuilding(d, b);
					if (own != null && own.index() != b) {
						continue;
					}
					for (int l = 0; l < q.lots().size(); l++) {
						Lot lot = q.lots().get(l);
						if (lot.doorX() < x0 || lot.doorZ() < z0 || lot.doorX() >= x1 || lot.doorZ() >= z1 || CityRepository.at(lot.doorX(), lot.doorZ()) != city) {
							continue; // of another map, or of the city, which has been walked already
						}
						int[] out = CityTerrain.doorSide(d, city.index(), lot.doorX(), lot.doorZ());
						if (out != null) {
							lots++;
							add(tiles, new Meta(q.kind().isReligious() ? "chiesa" : own != null ? "monumento" : "casa", q.osmRef() + "/" + l, out[0], out[1], CityTerrain.streetY(out[0], out[1]), b, l));
						}
					}
				}
				long t0 = System.nanoTime();
				new ArrayList<>(tiles.keySet()).parallelStream().forEach(k -> tile(city, (int) (k >> 32) * TILE, (int) (long) k * TILE, tiles.get(k), done));
				System.out.println("  riquadro " + c + " " + r + ": " + tiles.size() + " pezzi, " + (System.nanoTime() - t0) / 1_000_000_000 + " s, porte " + lots);
			}
		}
		conta(done, true, lots, "porte-provincia", "Tutte le case della provincia fuori dalla mappa della città");
	}

	private static void conta(List<Esito> done, boolean all, int lots, String report, String what) throws Exception {
		Map<String, int[]> count = new TreeMap<>();
		Map<String, Integer> why = new HashMap<>();
		List<Esito> bad = new ArrayList<>();
		for (Esito e : done) {
			int[] n = count.computeIfAbsent(e.meta.kind, x -> new int[2]);
			n[0]++;
			if (e.how.isEmpty()) {
				n[1]++;
			} else {
				bad.add(e);
				why.merge(e.how, 1, Integer::sum);
			}
		}
		count.forEach((k, n) -> System.out.printf("  %s: %d raggiunti su %d (%.1f%%)%n", k, n[1], n[0], 100.0 * n[1] / n[0]));
		System.out.println("  porte nei dati " + lots + "; perché no: " + why);
		bad.stream().limit(30).forEach(e -> System.out.println("  NO " + e.meta + " " + e.how));
		if (all) {
			StringBuilder s = new StringBuilder("tipo,che cosa,x,z,quota,perche\n");
			bad.stream().sorted(java.util.Comparator.comparing((Esito e) -> e.meta.kind).thenComparing(e -> e.meta.what)).forEach(e -> s.append(e.meta.kind).append(',').append(e.meta.what == null ? "" : e.meta.what.replace(',', ' ')).append(',').append(e.meta.x).append(',')
					.append(e.meta.z).append(',').append(e.meta.y).append(',').append(e.how).append('\n'));
			Files.createDirectories(Path.of("reports/accessibilita"));
			Files.writeString(Path.of("reports/accessibilita/" + report + "-non-raggiunte.csv"), s.toString());
			StringBuilder m = new StringBuilder("# Ogni porta, a piedi dalla strada\n\n> Scritto da `AccessibilitaTest` (`TRAPANI_PORTE=tutte`): non modificare a mano. " + what + ", senza il gioco: si parte dalle vie e si cammina, salendo un gradino alla volta.\n\n| Che cosa | Raggiunti | In tutto |\n|---|---:|---:|\n");
			count.forEach((k, n) -> m.append("| ").append(k).append(" | ").append(n[1]).append(" | ").append(n[0]).append(" |\n"));
			m.append("\nQuelle che non si raggiungono, una per una: [" + report + "-non-raggiunte.csv](" + report + "-non-raggiunte.csv). Perché: ").append(why).append(".\n");
			Files.writeString(Path.of("reports/accessibilita/" + report + ".md"), m.toString());
		}
		System.out.println("  muri da aprire: " + VARCHI.size());
		System.out.println("  porte su un cortile chiuso con un altro lato sulla via: " + SPOSTATE.size());
		if (all) {
			StringBuilder j = new StringBuilder("[\n");
			SPOSTATE.stream().sorted(java.util.Comparator.comparingLong((long[] v) -> v[0]).thenComparingLong(v -> v[1])).forEach(v -> j.append(j.length() > 2 ? ",\n" : "").append('\t').append(java.util.Arrays.toString(v)));
			Files.createDirectories(Path.of("build/fedelta"));
			Files.writeString(Path.of("build/fedelta/porte_spostate.json"), j.append("\n]\n").toString());
			Files.writeString(Path.of("build/fedelta/nei_cortili.json"), CORTILI.stream().map(java.util.Arrays::toString).toList().toString());
			Files.writeString(Path.of("build/fedelta/varchi.txt"), String.join("\n", new java.util.TreeSet<>(VARCHI)) + "\n");
		}
		int[] houses = count.get("casa");
		assertTrue(houses[1] > houses[0] * (report.equals("porte") ? 0.95 : 0.9), "houses reached: " + houses[1] + " of " + houses[0]);
	}

	private static void add(Map<Long, List<Meta>> tiles, Meta m) {
		tiles.computeIfAbsent((long) Math.floorDiv(m.x, TILE) << 32 | Math.floorDiv(m.z, TILE) & 0xFFFFFFFFL, k -> new ArrayList<>()).add(m);
	}

	private static void tile(CityRepository.Loaded city, int tx, int tz, List<Meta> goals, List<Esito> done) {
		int x0 = tx - MARGIN, z0 = tz - MARGIN, n = TILE + 2 * MARGIN, low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		ProtoChunk[] chunks = new ProtoChunk[(n / 16) * (n / 16)];
		for (int k = 0; k < chunks.length; k++) {
			int cx = (x0 >> 4) + k % (n / 16), cz = (z0 >> 4) + k / (n / 16);
			chunks[k] = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(MIN, 960), containers, null);
			CityChunkBuilder.build(chunks[k], city);
		}
		for (int x = x0; x < x0 + n; x += 8) {
			for (int z = z0; z < z0 + n; z += 8) {
				int y = CityTerrain.groundY(x, z);
				low = Math.min(low, y);
				high = Math.max(high, y);
			}
		}
		low = Math.max(MIN + 1, low - 6);
		int h = high + 10 - low;
		// where one stands: for each cell, how high over its bottom the feet are, or -1
		float[] feet = new float[n * n * h];
		java.util.Arrays.fill(feet, -1);
		for (int dx = 0; dx < n; dx++) {
			for (int dz = 0; dz < n; dz++) {
				ProtoChunk c = chunks[(dz >> 4) * (n / 16) + (dx >> 4)];
				Corpo under = corpo(state(c, dx, low - 1, dz)), here = corpo(state(c, dx, low, dz)), over = corpo(state(c, dx, low + 1, dz)), more;
				for (int y = 0; y < h; y++) {
					more = corpo(state(c, dx, low + y + 2, dz));
					float at = here.free ? !under.free && under.top >= 0.99 && under.top <= 1.01 ? 0 : -1 : here.top <= 0.95 ? here.top : -1;
					if (at >= 0 && over.free && (at <= 0.2 || more.free)) {
						feet[(dz * n + dx) * h + y] = at + 1;
					}
					under = here;
					here = over;
					over = more;
				}
			}
		}
		// from the middle of the streets
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		boolean[] seen = new boolean[feet.length];
		CityData d = city.data();
		for (int r : city.index().roads(x0, z0, x0 + n - 1, z0 + n - 1)) {
			Road road = d.roads().get(r);
			if (road.kind() == RoadKind.RAIL || road.kind() == RoadKind.MOTORWAY || road.kind() == RoadKind.PATH) {
				continue;
			}
			for (int k = 1; k < road.line().size(); k++) {
				double ax = road.line().x(k - 1) / 10.0, az = road.line().z(k - 1) / 10.0, bx = road.line().x(k) / 10.0, bz = road.line().z(k) / 10.0, l = Math.hypot(bx - ax, bz - az);
				for (double s = 0; s <= l; s += 3) {
					int px = (int) Math.floor(ax + (bx - ax) * s / Math.max(1e-6, l)) - x0, pz = (int) Math.floor(az + (bz - az) * s / Math.max(1e-6, l)) - z0;
					if (px < 0 || pz < 0 || px >= n || pz >= n) {
						continue;
					}
					int y = CityTerrain.streetY(px + x0, pz + z0) + 1 - low;
					for (int o : new int[] {0, 1, -1}) {
						int i = y + o < 0 || y + o >= h ? -1 : (pz * n + px) * h + y + o;
						if (i >= 0 && feet[i] > 0 && !seen[i]) {
							seen[i] = true;
							queue.add(new int[] {px, pz, y + o});
						}
					}
				}
			}
		}
		while (!queue.isEmpty()) {
			int[] p = queue.poll();
			float at = p[2] + feet[(p[1] * n + p[0]) * h + p[2]];
			for (int k = 0; k < 4; k++) {
				int qx = p[0] + (k == 0 ? 1 : k == 1 ? -1 : 0), qz = p[1] + (k == 2 ? 1 : k == 3 ? -1 : 0);
				if (qx < 0 || qz < 0 || qx >= n || qz >= n) {
					continue;
				}
				for (int y = Math.max(0, p[2] - 2); y <= Math.min(h - 1, p[2] + 2); y++) {
					int i = (qz * n + qx) * h + y;
					if (feet[i] > 0 && !seen[i] && Math.abs(y + feet[i] - at) <= 1.05) {
						seen[i] = true;
						queue.add(new int[] {qx, qz, y});
					}
				}
			}
		}
		boolean[] shut = new boolean[seen.length]; // the yards already looked at
		for (Meta m : goals) {
			int gx = m.x - x0, gz = m.z - z0, gy = m.y + 1 - low;
			boolean stands = false, reached = false;
			int around = m.kind.equals("casa") || m.kind.equals("chiesa") || m.kind.equals("monumento") ? 0 : 3;
			for (int ox = -around; ox <= around && !reached; ox++) {
				for (int oz = -around; oz <= around && !reached; oz++) {
					for (int o = -2; o <= 2; o++) {
						int i = gy + o < 0 || gy + o >= h || gx + ox < 0 || gz + oz < 0 || gx + ox >= n || gz + oz >= n ? -1 : ((gz + oz) * n + gx + ox) * h + gy + o;
						stands |= i >= 0 && feet[i] > 0;
						reached |= i >= 0 && seen[i];
					}
				}
			}
			String how = reached ? "" : stands ? "non ci si arriva" : "davanti: " + name(state(chunks[(gz >> 4) * (n / 16) + (gx >> 4)], gx, m.y + 1, gz));
			if (!reached && System.getenv("TRAPANI_PORTE_DISEGNO") != null) { // the ground round it: how high over the threshold one stands, * where one has come
				StringBuilder t = new StringBuilder(m + " " + how + "\n");
				for (int y = 0; y < 5; y++) {
					t.append(' ').append(name(state(chunks[(gz >> 4) * (n / 16) + (gx >> 4)], gx, m.y + y - 1, gz)));
				}
				for (int oz = -6; oz <= 6; oz++) {
					t.append("\n   ");
					for (int ox = -8; ox <= 8; ox++) {
						String c = "  . ";
						for (int o = -3; o <= 6; o++) {
							int i = gy + o < 0 || gy + o >= h || gx + ox < 0 || gz + oz < 0 || gx + ox >= n || gz + oz >= n ? -1 : ((gz + oz) * n + gx + ox) * h + gy + o;
							if (i >= 0 && feet[i] > 0) {
								c = String.format(java.util.Locale.ROOT, "%3.1f%s", o + feet[i] - 1, seen[i] ? "*" : " ");
								break;
							}
						}
						t.append(ox == 0 && oz == 0 ? "[" + c.trim() + "]" : c);
					}
				}
				System.out.println("DISEGNO " + t);
			}
			done.add(new Esito(m, how));
			if (!reached && stands) {
				if (varco(city, x0, z0, low, n, h, feet, seen, shut, gx, gz, gy) && m.building >= 0) {
					CORTILI.add(new long[] {d.buildings().get(m.building).osmRef(), m.lot});
				}
			}
			if (!reached && m.building >= 0) {
				Building q = d.buildings().get(m.building);
				it.trapanimafia.world.gen.House house = it.trapanimafia.world.gen.Houses.of(d, city.index(), m.building);
				int level = CityTerrain.lotY(d, city.index(), m.building, m.lot);
				double best = -1;
				long[] where = null;
				for (it.trapanimafia.world.gen.Fronts.Front f : house == null ? List.<it.trapanimafia.world.gen.Fronts.Front>of() : house.fronts.all) {
					if (f.lot != m.lot || f.length() < 3) {
						continue;
					}
					for (int c = 1; c < f.length() - 1; c++) {
						int ox = f.x(c) + f.side.dx - x0, oz = f.z(c) + f.side.dz - z0;
						if (ox < 0 || oz < 0 || ox >= n || oz >= n) {
							continue;
						}
						for (int o = -1; o <= 1; o++) {
							int i = level + 1 + o - low < 0 || level + 1 + o - low >= h ? -1 : (oz * n + ox) * h + level + 1 + o - low;
							if (i >= 0 && seen[i]) {
								double worth = (f.flat(c) ? 4 : 0) - Math.abs(o) * 6 + Math.min(c, f.length() - 1 - c) * 0.3 + 20;
								if (worth > best) {
									best = worth;
									where = new long[] {q.osmRef(), m.lot, q.lots().get(m.lot).doorX(), q.lots().get(m.lot).doorZ(), f.x(c), f.z(c)};
								}
							}
						}
					}
				}
				if (where != null) {
					SPOSTATE.add(where);
				}
			}
		}
	}

	/** From a door nobody comes to: all the yard it gives on, and the wall one block thick, that is no house, with somebody already on its other side, nearest to the door. */
	private static boolean varco(CityRepository.Loaded city, int x0, int z0, int low, int n, int h, float[] feet, boolean[] seen, boolean[] shut, int gx, int gz, int gy) {
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		for (int o = -2; o <= 2; o++) {
			int i = gy + o < 0 || gy + o >= h ? -1 : (gz * n + gx) * h + gy + o;
			if (i >= 0 && feet[i] > 0) {
				if (shut[i]) {
					return APERTI.contains(x0 + "," + z0 + "," + i);
				}
				shut[i] = true;
				queue.add(new int[] {gx, gz, gy + o});
			}
		}
		int bx = 0, bz = 0;
		double best = 60;
		List<Integer> yard = new ArrayList<>();
		while (!queue.isEmpty()) {
			int[] p = queue.poll();
			yard.add((p[1] * n + p[0]) * h + p[2]);
			float at = p[2] + feet[(p[1] * n + p[0]) * h + p[2]];
			for (int k = 0; k < 4; k++) {
				int sx = k == 0 ? 1 : k == 1 ? -1 : 0, sz = k == 2 ? 1 : k == 3 ? -1 : 0, qx = p[0] + sx, qz = p[1] + sz;
				if (qx < 1 || qz < 1 || qx >= n - 1 || qz >= n - 1) {
					continue;
				}
				boolean on = false;
				for (int y = Math.max(0, p[2] - 2); y <= Math.min(h - 1, p[2] + 2); y++) {
					int i = (qz * n + qx) * h + y;
					if (feet[i] > 0 && Math.abs(y + feet[i] - at) <= 1.05) {
						on = true;
						if (!shut[i]) {
							shut[i] = true;
							queue.add(new int[] {qx, qz, y});
						}
					}
				}
				if (on || CityTerrain.built(city.data(), city.index(), qx + x0, qz + z0)) {
					continue;
				}
				int rx = qx + sx, rz = qz + sz;
				for (int y = Math.max(0, p[2] - 1); y <= Math.min(h - 1, p[2] + 1); y++) {
					int i = (rz * n + rx) * h + y;
					double far = Math.hypot(qx - gx, qz - gz);
					if (feet[i] > 0 && seen[i] && Math.abs(y + feet[i] - at) <= 1.05 && far < best) {
						best = far;
						bx = qx + x0;
						bz = qz + z0;
					}
				}
			}
		}
		if (best < 60) {
			VARCHI.add(bx + "," + bz);
			yard.forEach(i -> APERTI.add(x0 + "," + z0 + "," + i));
			return true;
		}
		return false;
	}

	private static String name(BlockState s) {
		return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	private static BlockState state(ProtoChunk c, int dx, int y, int dz) {
		return c.getSection(y - MIN >> 4).getBlockState(dx & 15, y & 15, dz & 15);
	}
}
