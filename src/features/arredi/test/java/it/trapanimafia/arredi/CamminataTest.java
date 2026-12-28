package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.monument.Monument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A walk into the houses (phase 32-bis [NC2-23], after [NC-10]): from the streets a flood that goes where a player can, a step or a jump of a block and a quarter, a free head, the rungs of a ladder.
 * How many houses are gone up to their top floor, how many shops are entered as far as the counter: a block of houses for each age of the town and for some towns of the province. With
 * {@code TRAPANI_CAMMINATA=tutte} all the towns, and what is missed is written in reports/camminata.
 */
class CamminataTest {
	/** How wide a place is, and how much more is built round it for whoever has to go round. */
	private static final int LATO = 112, MARGINE = 32, MIN = -64;
	private static final double SALTO = 1.26;
	private static PalettedContainerFactory containers;

	/** A place to walk in: what it is, its middle. */
	private record Zona(String nome, int x, int z) {
	}

	/** One age of Trapani each: the old town, the avenues of the nineteenth century, the flats, the houses of today, the mountain. */
	private static final List<Zona> EPOCHE = List.of(new Zona("centro_storico", -420, 180), new Zona("ottocento", 560, -160), new Zona("condomini", 2100, -500), new Zona("casa_santa", 3812, 10), new Zona("erice", 6420, -2050));
	private static final List<String> PAESI = List.of("mazara_del_vallo", "marsala", "salemi", "custonaci");

	/** What has been found in a place: houses gone up to the top of how many, shops as far as the counter of how many; what is missed. */
	private static final class Conto {
		int case_, cima, ali, chiuse, botteghe, banco, senza;
		final List<String> mancati = new ArrayList<>();
	}

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
	}

	/** How high one stands on a state, whether one goes through it, whether one climbs it. */
	private record Corpo(float top, boolean free, boolean scala, boolean gradino) {
	}

	private static final Map<BlockState, Corpo> CORPI = new ConcurrentHashMap<>();

	private static Corpo corpo(BlockState s) {
		return CORPI.computeIfAbsent(s, b -> {
			String name = BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath();
			boolean opens = b.getProperties().stream().anyMatch(p -> p.getName().equals("open"));
			if (b.getBlock() instanceof DoorBlock || b.getBlock() instanceof FenceGateBlock || b.getBlock() instanceof TrapDoorBlock || opens && !name.startsWith("finestra")) {
				return new Corpo(0, true, false, false); // one opens it
			}
			if (b.getBlock() instanceof LadderBlock || name.contains("scala_a_pioli")) {
				return new Corpo(0, true, true, false);
			}
			VoxelShape shape = b.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			if (shape.isEmpty()) {
				return new Corpo(0, true, false, false);
			}
			// what leaves half of the cell free is no wall: one goes round it
			boolean slim = shape.toAabbs().stream().mapToDouble(a -> a.getXsize() * a.getZsize()).sum() < 0.42;
			return new Corpo((float) shape.max(Direction.Axis.Y), slim, false, b.getBlock() instanceof StairBlock);
		});
	}

	private static Conto cammina(Zona zona) throws Exception {
		CityRepository.Loaded city = CityRepository.at(zona.x, zona.z);
		int x0 = (zona.x - LATO / 2 >> 4) * 16 - MARGINE, z0 = (zona.z - LATO / 2 >> 4) * 16 - MARGINE, n = LATO + 2 * MARGINE, low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, m = n / 16;
		ProtoChunk[] chunks = new ProtoChunk[m * m];
		for (int k = 0; k < chunks.length; k++) {
			chunks[k] = new ProtoChunk(new ChunkPos((x0 >> 4) + k % m, (z0 >> 4) + k / m), UpgradeData.EMPTY, LevelHeightAccessor.create(MIN, 960), containers, null);
			CityChunkBuilder.build(chunks[k], city);
		}
		for (int x = x0; x < x0 + n; x += 6) {
			for (int z = z0; z < z0 + n; z += 6) {
				int y = CityTerrain.groundY(x, z);
				low = Math.min(low, y);
				high = Math.max(high, y);
			}
		}
		List<Integer> houses = new ArrayList<>();
		for (int b : city.index().buildings(x0, z0, x0 + n - 1, z0 + n - 1)) {
			Building q = city.data().buildings().get(b);
			if (Monument.ofBuilding(city.data(), b) == null && !q.kind().isReligious() && Houses.of(city.data(), city.index(), b) != null) {
				houses.add(b);
				for (int l = 0; l < q.lots().size(); l++) {
					high = Math.max(high, CityTerrain.lotY(city.data(), city.index(), b, l) + q.lotHeight(l) + 6);
				}
			}
		}
		low = Math.max(MIN + 1, low - 4);
		int h = high + 4 - low;
		// where one can be: for each cell how high over its bottom the feet are, more by one; 0 where one cannot
		float[] feet = new float[n * n * h];
		boolean[] rungs = new boolean[feet.length], step = new boolean[feet.length], head = new boolean[feet.length];
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int dz = 0; dz < n; dz++) {
			for (int dx = 0; dx < n; dx++) {
				ProtoChunk c = chunks[(dz >> 4) * m + (dx >> 4)];
				Corpo[] column = new Corpo[h + 4];
				for (int y = 0; y < column.length; y++) {
					column[y] = corpo(c.getBlockState(p.set(x0 + dx, low - 1 + y, z0 + dz)));
				}
				for (int y = 0; y < h; y++) {
					Corpo under = column[y], here = column[y + 1], over = column[y + 2], more = column[y + 3];
					int i = (dz * n + dx) * h + y;
					float at = here.scala ? 0 : here.free ? !under.free && under.top >= 0.93 ? under.top - 1 : under.scala ? 0 : -9 : here.top <= 0.95 ? here.top : -9;
					if (at > -1 && over.free && (at <= 0.2 || more.free)) {
						feet[i] = at + 1;
						rungs[i] = here.scala;
						step[i] = under.gradino || here.gradino;
						head[i] = more.free;
					}
				}
			}
		}
		boolean[] seen = new boolean[feet.length];
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		for (int r : city.index().roads(x0, z0, x0 + n - 1, z0 + n - 1)) {
			Road road = city.data().roads().get(r);
			if (road.kind() == RoadKind.RAIL || road.kind() == RoadKind.MOTORWAY || road.kind() == RoadKind.PATH) {
				continue;
			}
			for (int k = 1; k < road.line().size(); k++) {
				double ax = road.line().x(k - 1) / 10.0, az = road.line().z(k - 1) / 10.0, bx = road.line().x(k) / 10.0, bz = road.line().z(k) / 10.0, l = Math.hypot(bx - ax, bz - az);
				for (double s = 0; s <= l; s += 2) {
					int px = (int) Math.floor(ax + (bx - ax) * s / Math.max(1e-6, l)) - x0, pz = (int) Math.floor(az + (bz - az) * s / Math.max(1e-6, l)) - z0;
					if (px < 0 || pz < 0 || px >= n || pz >= n) {
						continue;
					}
					int y = CityTerrain.streetY(px + x0, pz + z0) + 1 - low;
					for (int o = -1; o <= 1; o++) {
						arriva(px, pz, y + o, n, h, feet, seen, queue);
					}
				}
			}
		}
		while (!queue.isEmpty()) {
			int[] q = queue.poll();
			int i = (q[1] * n + q[0]) * h + q[2];
			float at = q[2] + feet[i] - 1;
			if (rungs[i]) { // up and down a ladder, and off it at the top
				arriva(q[0], q[1], q[2] + 1, n, h, feet, seen, queue);
				arriva(q[0], q[1], q[2] - 1, n, h, feet, seen, queue);
			} else if (q[2] > 0 && rungs[i - 1]) {
				arriva(q[0], q[1], q[2] - 1, n, h, feet, seen, queue);
			}
			for (int k = 0; k < 4; k++) {
				int qx = q[0] + (k == 0 ? 1 : k == 1 ? -1 : 0), qz = q[1] + (k == 2 ? 1 : k == 3 ? -1 : 0);
				if (qx < 0 || qz < 0 || qx >= n || qz >= n) {
					continue;
				}
				for (int y = Math.max(0, q[2] - 3); y <= Math.min(h - 1, q[2] + 2); y++) {
					int j = (qz * n + qx) * h + y;
					double up = y + feet[j] - 1 - at;
					if (feet[j] > 0 && !seen[j] && up <= SALTO && up >= -3.2 && (up <= 0.6 || step[j] || head[i])) {
						seen[j] = true;
						queue.add(new int[] {qx, qz, y});
					}
				}
			}
		}
		Conto conto = new Conto();
		for (int b : houses) {
			Building q = city.data().buildings().get(b);
			House house = Houses.of(city.data(), city.index(), b);
			for (int l = 0; l < q.lots().size(); l++) {
				if (q.lots().get(l).doorX() == Integer.MIN_VALUE || CityTerrain.doorSide(city.data(), city.index(), q.lots().get(l).doorX(), q.lots().get(l).doorZ()) == null) {
					conto.senza++;
					continue; // the back of another house, or walled in between two: nobody lives there
				}
				Interior[] wings = house.lot(l).inside();
				int ground = CityTerrain.lotY(city.data(), city.index(), b, l), most = 0, best = -1;
				boolean within = true;
				for (Interior in : wings) {
					most = Math.max(most, in.plot.levels);
					within &= in.plot.x0 >= x0 + 2 && in.plot.z0 >= z0 + 2 && in.plot.x0 + in.plot.w <= x0 + n - 2 && in.plot.z0 + in.plot.h <= z0 + n - 2;
				}
				int mx = q.lots().get(l).doorX(), mz = q.lots().get(l).doorZ();
				if (!within || mx < x0 + MARGINE || mz < z0 + MARGINE || mx >= x0 + n - MARGINE || mz >= z0 + n - MARGINE) {
					continue; // who has to go round it would go out of what is built
				}
				for (Interior in : wings) {
					int top = -1;
					for (int k = 0; k < in.plot.levels; k++) {
						if (arrivati(in, k, ground + in.plot.floors[k] + 1 - low, x0, z0, n, h, feet, seen) > 0) {
							top = k;
						}
					}
					conto.ali++;
					if (top < 0) {
						conto.chiuse++;
						conto.mancati.add(String.format(Locale.ROOT, "%s;%d/%d;%d;%d;un'ala chiusa;%s", zona.nome, q.osmRef(), l, in.plot.x0 + in.plot.w / 2, in.plot.z0 + in.plot.h / 2, in.stairs.kind));
					}
					if (in.plot.levels == most) {
						best = Math.max(best, top);
					}
					if (in.trade != null && !in.customers.isEmpty()) {
						conto.botteghe++;
						boolean there = false;
						for (int[] at : in.customers) {
							there |= vicino(at[0] - x0, at[1] - z0, ground + at[4] + 1 - low, n, h, seen);
						}
						if (there) {
							conto.banco++;
						} else {
							int[] at = in.customers.getFirst();
							conto.mancati.add(String.format(Locale.ROOT, "%s;%d/%d;%d;%d;il banco;%s", zona.nome, q.osmRef(), l, at[0], at[1], in.trade));
						}
					}
				}
				conto.case_++;
				if (best == most - 1) {
					conto.cima++;
				} else {
					conto.mancati.add(String.format(Locale.ROOT, "%s;%d/%d;%d;%d;%s", zona.nome, q.osmRef(), l, mx, mz, best < 0 ? "non si entra;" + most + " piani" : "piano " + best + " di " + (most - 1) + ";"));
					if (System.getenv("TRAPANI_CAMMINATA_DISEGNO") != null) {
						disegna(zona.nome + " " + q.osmRef() + "/" + l + " porta " + mx + "," + mz + " suolo " + ground, chunks, x0, z0, low, n, h, m, mx, mz, ground + 1, feet, seen);
					}
				}
			}
		}
		return conto;
	}

	/** The ground round a door where one does not go in: how high over the threshold one stands, a star where one has come; and the blocks of the door's column. */
	private static void disegna(String title, ProtoChunk[] chunks, int x0, int z0, int low, int n, int h, int m, int x, int z, int y, float[] feet, boolean[] seen) {
		StringBuilder t = new StringBuilder(title);
		for (int k = -2; k <= 3; k++) {
			BlockState s = chunks[(z - z0 >> 4) * m + (x - x0 >> 4)].getBlockState(new BlockPos(x, y + k, z));
			t.append(' ').append(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath());
		}
		for (int oz = -6; oz <= 6; oz++) {
			t.append("\n   ");
			for (int ox = -9; ox <= 9; ox++) {
				String c = "  . ";
				for (int o = -3; o <= 5; o++) {
					int i = y + o - low < 0 || y + o - low >= h || x + ox < x0 || z + oz < z0 || x + ox >= x0 + n || z + oz >= z0 + n ? -1 : ((z + oz - z0) * n + x + ox - x0) * h + y + o - low;
					if (i >= 0 && feet[i] > 0) {
						c = String.format(Locale.ROOT, "%4.1f%s", o + feet[i] - 1, seen[i] ? "*" : " ").substring(1);
						break;
					}
				}
				t.append(ox == 0 && oz == 0 ? "[" + c.trim() + "]" : c);
			}
		}
		System.out.println("DISEGNO " + t);
	}

	private static void arriva(int x, int z, int y, int n, int h, float[] feet, boolean[] seen, ArrayDeque<int[]> queue) {
		int i = y < 0 || y >= h ? -1 : (z * n + x) * h + y;
		if (i >= 0 && feet[i] > 0 && !seen[i]) {
			seen[i] = true;
			queue.add(new int[] {x, z, y});
		}
	}

	/** How many columns of the rooms of a storey one has come to. */
	private static int arrivati(Interior in, int storey, int y, int x0, int z0, int n, int h, float[] feet, boolean[] seen) {
		int many = 0;
		for (int i = 0; i < in.plot.columns(); i++) {
			int x = in.plot.x(i) - x0, z = in.plot.z(i) - z0;
			if (in.at(x + x0, z + z0, storey) == null || x < 0 || z < 0 || x >= n || z >= n) {
				continue;
			}
			for (int o = 0; o <= 1; o++) {
				int k = y + o < 0 || y + o >= h ? -1 : (z * n + x) * h + y + o;
				if (k >= 0 && seen[k]) {
					many++;
					break;
				}
			}
		}
		return many;
	}

	private static boolean vicino(int x, int z, int y, int n, int h, boolean[] seen) {
		for (int dz = -1; dz <= 1; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int o = 0; o <= 1; o++) {
					int i = x + dx < 0 || z + dz < 0 || x + dx >= n || z + dz >= n || y + o < 0 || y + o >= h ? -1 : ((z + dz) * n + x + dx) * h + y + o;
					if (i >= 0 && seen[i]) {
						return true;
					}
				}
			}
		}
		return false;
	}

	@Test
	void upToTheTopAndAsFarAsTheCounter() throws Exception {
		boolean all = "tutte".equals(System.getenv("TRAPANI_CAMMINATA"));
		List<Zona> places = new ArrayList<>(EPOCHE);
		for (var c : Comuni.all()) {
			if (!c.id().equals("trapani") && (all || PAESI.contains(c.id()))) {
				int[] mid = it.trapanimafia.provincia.Piazze.centro(c.id());
				places.add(new Zona(c.id(), mid[0], mid[1]));
			}
		}
		Map<Zona, Conto> found = new ConcurrentHashMap<>();
		List<String> broken = Collections.synchronizedList(new ArrayList<>());
		places.parallelStream().forEach(z -> {
			try {
				found.put(z, cammina(z));
			} catch (Exception e) {
				broken.add(z + " " + e);
			}
		});
		assertTrue(broken.isEmpty(), broken.toString());
		List<String> missed = new ArrayList<>(), low = new ArrayList<>();
		int houses = 0, tops = 0, shops = 0, counters = 0;
		StringBuilder sheet = new StringBuilder("zona;case;fino all'ultimo piano;ali;ali chiuse;botteghe;fino al banco;lotti senza porta\n");
		for (Zona z : places) {
			Conto c = found.get(z);
			System.out.printf("  %s: %d case, %d fino in cima; %d ali, %d chiuse; %d botteghe, %d fino al banco; %d senza porta%n", z.nome, c.case_, c.cima, c.ali, c.chiuse, c.botteghe, c.banco, c.senza);
			sheet.append(String.format("%s;%d;%d;%d;%d;%d;%d;%d\n", z.nome, c.case_, c.cima, c.ali, c.chiuse, c.botteghe, c.banco, c.senza));
			missed.addAll(c.mancati);
			houses += c.case_;
			tops += c.cima;
			shops += c.botteghe;
			counters += c.banco;
			if (c.cima < c.case_ * 0.9 || c.banco < c.botteghe * 0.9 || c.chiuse > c.ali * 0.3) {
				low.add(z.nome);
			}
		}
		missed.sort(java.util.Comparator.comparing((String s) -> s.contains("un'ala chiusa")));
		missed.stream().limit(all ? 0 : 40).forEach(s -> System.out.println("  MANCA " + s));
		if (all) {
			Path dir = Path.of("reports/camminata");
			Files.createDirectories(dir);
			Files.writeString(dir.resolve("zone.csv"), sheet);
			Files.writeString(dir.resolve("mancati.csv"), "zona;casa;x;z;fin dove;che cosa\n" + String.join("\n", missed) + "\n");
		}
		System.out.printf("  in tutto %d case, %d fino in cima; %d botteghe, %d fino al banco%n", houses, tops, shops, counters);
		assertTrue(houses > 200 && shops > 6, houses + " " + shops);
		assertTrue(low.isEmpty(), "too few in " + low);
	}
}
