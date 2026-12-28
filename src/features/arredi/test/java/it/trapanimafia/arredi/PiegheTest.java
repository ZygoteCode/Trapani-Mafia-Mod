package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.CuneoBlock;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.gen.Fronts;
import it.trapanimafia.world.gen.Linea;
import it.trapanimafia.world.gen.Pieghe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The walls that run askew on their true line (phase 32-bis [NC2-12]): one wall from end to end, nothing inside out, and one bumps into what one sees. */
class PiegheTest {
	/** Two corners of the old town: the Corso by the Cathedral, and the lanes about Via Garibaldi. */
	private static final int[][] PLACES = {{-540, 170, -470, 250}, {-60, -90, 10, -30}};
	private static final List<Town> TOWNS = new ArrayList<>();

	@BeforeAll
	static void build() throws Exception {
		GameBlocks.containers();
		Linea.dove(Linea.Dove.TUTTO);
		for (int[] q : PLACES) {
			TOWNS.add(new Town(q[0], q[1], q[2], q[3]));
		}
	}

	@AfterAll
	static void back() {
		Linea.dove(Linea.Dove.PROVA);
	}

	private interface Colonna {
		void vede(Town town, Fronts.Front f, int c, int base);
	}

	/** Every column of the askew fronts of the two places, away from the edges of what is built. */
	private static int colonne(Colonna each) {
		int n = 0;
		for (int k = 0; k < PLACES.length; k++) {
			int[] q = PLACES[k];
			CityRepository.Loaded l = CityRepository.at(q[0], q[1]);
			for (int b : l.index().buildings(q[0] + 4, q[1] + 4, q[2] - 4, q[3] - 4)) {
				if (it.trapanimafia.world.gen.monument.Monument.ofBuilding(l.data(), b) != null) {
					continue;
				}
				for (Fronts.Front f : Fronts.of(l.data().buildings().get(b), (x, z) -> !CityTerrain.built(l.data(), l.index(), x, z)).all) {
					for (int c = 0; c < f.length(); c++) {
						if (f.storto(c) && f.x(c) > q[0] + 4 && f.x(c) < q[2] - 4 && f.z(c) > q[1] + 4 && f.z(c) < q[3] - 4) {
							each.vede(TOWNS.get(k), f, c, CityTerrain.standY(f.x(c) + f.side.dx, f.z(c) + f.side.dz));
							n++;
						}
					}
				}
			}
		}
		return n;
	}

	private static Pieghe.Piega piega(Town t, int x, int y, int z) {
		return Pieghe.di(t, x, y, z, t.getBlockState(new BlockPos(x, y, z)));
	}

	/** Where a corner of a cell goes, in the world. */
	private static double[] punto(Pieghe.Piega p, int x, int z, int corner) {
		return new double[] {x + p.angoli()[corner * 2], z + p.angoli()[corner * 2 + 1]};
	}

	/** The number of the outer corner of a wall cell at an end of its column. */
	private static int fuori(Fronts.Side s, int end) {
		return s.alongX() ? end + (s.dz > 0 ? 2 : 0) : (s.dx > 0 ? 1 : 0) + end * 2;
	}

	@Test
	void oneWallFromEndToEnd() {
		int[] n = new int[4];
		int columns = colonne((t, f, c, base) -> {
			double low = Math.min((f.linea(c, 0) - f.faccia(c)) * (f.side.dx + f.side.dz), (f.linea(c, 1) - f.faccia(c)) * (f.side.dx + f.side.dz));
			assertTrue(low > -0.75, "the line passes behind the wall by " + low);
			for (int y = base; y < base + 16; y++) {
				BlockState s = t.getBlockState(new BlockPos(f.x(c), y, f.z(c)));
				Pieghe.Piega p = piega(t, f.x(c), y, f.z(c));
				if (p == null) {
					assertTrue(s.isAir() || y < base + 3 || !t.getBlockState(new BlockPos(f.x(c) + f.side.dx, y, f.z(c) + f.side.dz)).isAir(), "a wall left on the grid at " + f.x(c) + "," + y + "," + f.z(c));
					continue;
				}
				n[0]++;
				if (c + 1 >= f.length() || !f.storto(c + 1) || Math.abs(f.linea(c, 1) - f.linea(c + 1, 0)) > 0.02) {
					continue;
				}
				Pieghe.Piega q = piega(t, f.x(c + 1), y, f.z(c + 1));
				if (q == null || s.isAir() || t.getBlockState(new BlockPos(f.x(c + 1), y, f.z(c + 1))).isAir()) {
					continue;
				}
				double[] a = punto(p, f.x(c), f.z(c), fuori(f.side, 1)), b = punto(q, f.x(c + 1), f.z(c + 1), fuori(f.side, 0));
				assertEquals(a[0], b[0], 0.021, "the wall breaks at " + f.x(c) + "," + y + "," + f.z(c));
				assertEquals(a[1], b[1], 0.021, "the wall breaks at " + f.x(c) + "," + y + "," + f.z(c));
				n[1]++;
			}
		});
		System.out.println("  colonne " + columns + ", blocchi di muro piegati " + n[0] + ", giunti " + n[1]);
		assertTrue(columns > 300 && n[0] > 4_000 && n[1] > 3_000, columns + " " + n[0] + " " + n[1]);
	}

	/** The four corners of every cell go round the same way as before: nothing is drawn from behind, nothing is folded on itself. */
	@Test
	void nothingInsideOut() {
		int n = 0, gone = 0, corners = 0;
		double most = 0;
		for (int k = 0; k < PLACES.length; k++) {
			int[] q = PLACES[k];
			for (int z = q[1] + 4; z < q[3] - 4; z++) {
				for (int x = q[0] + 4; x < q[2] - 4; x++) {
					CityRepository.Loaded l = CityRepository.at(x, z);
					Linea.Cella cell = Linea.di(l.data(), l.index(), x, z);
					if (cell == null) {
						continue;
					}
					corners += cell.angolo == null ? 0 : 1;
					for (int y = 62; y < 92; y++) {
						Pieghe.Piega p = piega(TOWNS.get(k), x, y, z);
						if (p == null || p.nascosto()) {
							gone += p == null ? 0 : 1;
							continue;
						}
						n++;
						int[] round = {0, 1, 3, 2};
						float[] a = p.angoli();
						double area = 0;
						for (int i = 0; i < 4; i++) {
							int u = round[i] * 2, v = round[(i + 1) % 4] * 2, w = round[(i + 2) % 4] * 2;
							double turn = (a[v] - a[u]) * (a[w + 1] - a[v + 1]) - (a[v + 1] - a[u + 1]) * (a[w] - a[v]);
							assertTrue(turn > -0.35, "a cell folded on itself at " + x + "," + y + "," + z + " " + java.util.Arrays.toString(a) + " " + TOWNS.get(k).getBlockState(new BlockPos(x, y, z)));
							area += (a[u] * a[v + 1] - a[v] * a[u + 1]) / 2;
							most = Math.max(most, Math.max(Math.abs(a[u] - (round[i] & 1)), Math.abs(a[u + 1] - (round[i] >> 1))));
						}
						assertTrue(area > 0.05 && area < 5, "a cell of " + area + " square metres at " + x + "," + y + "," + z + " " + java.util.Arrays.toString(a) + " " + TOWNS.get(k).getBlockState(new BlockPos(x, y, z)));
					}
				}
			}
		}
		System.out.printf("  celle piegate %d, cunei e pezzi di cornice nascosti %d, spigoli %d, lo spostamento piu' grande %.2f%n", n, gone, corners, most);
		assertTrue(n > 6_000 && gone > 2_500 && corners > 10 && most < 2.6, n + " " + gone + " " + corners + " " + most);
	}

	/** Whether the side of a wall cell that belongs to a front stands on its line, by the end that is not a corner of the house. */
	private static boolean sullaLinea(Pieghe.Piega p, Fronts.Front f, int c) {
		int end = c > 0 ? 0 : 1;
		double[] at = punto(p, f.x(c), f.z(c), fuori(f.side, end));
		return Math.abs((f.side.alongX() ? at[1] : at[0]) - f.linea(c, end)) < 0.02;
	}

	/** Down in the street the wall comes forward only where nobody can stand in the notch, and there one bumps into it and not into the air before it. */
	@Test
	void oneBumpsIntoWhatOneSees() {
		int[] n = new int[3];
		colonne((t, f, c, base) -> {
			for (int y = base; y < base + 3; y++) {
				BlockPos before = new BlockPos(f.x(c) + f.side.dx, y, f.z(c) + f.side.dz);
				BlockState s = t.getBlockState(before);
				Pieghe.Piega p = piega(t, f.x(c), y, f.z(c));
				// a wall at a corner may have come forward only on its other side
				if (p == null || !sullaLinea(p, f, c) || t.getBlockState(new BlockPos(f.x(c), y, f.z(c))).isAir()) {
					n[1]++;
					continue;
				}
				assertFalse(s.isAir(), "one stands with the head in the wall at " + before);
				VoxelShape body = Pieghe.spazio(t, before, s, s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
				int out = f.side.dx + f.side.dz;
				for (int k = 0; k < 4; k++) { // in the middle of each strip the wall reaches the line, all the way up
					double along = (k + 0.5) / 4, line = (f.linea(c, 0) + (f.linea(c, 1) - f.linea(c, 0)) * along - f.faccia(c)) * out;
					if (line < 0.08) {
						continue;
					}
					for (double at : new double[] {line * 0.5, line - 0.05}) {
						double u = out > 0 ? at : 1 - at, x = f.side.alongX() ? along : u, z = f.side.alongX() ? u : along;
						for (double h : new double[] {0.1, 0.5, 0.9}) {
							assertTrue(body.toAabbs().stream().anyMatch(b -> b.contains(x, h, z)), "a hole in the wall at " + before + " " + s + " strip " + k + " line " + line + " " + body);
						}
					}
				}
				n[0]++;
			}
		});
		System.out.println("  celle della strada chiuse dal muro vero " + n[0] + ", rimaste sulla griglia " + n[1]);
		assertTrue(n[0] > 500, "" + n[0]);
	}

	/** Without its wedge a piece of wall goes back to the grid, and the wall beside shows its flank. */
	@Test
	void aMissingBlockSwitchesTheLineOff() throws Exception {
		Town t = new Town(PLACES[0][0], PLACES[0][1], PLACES[0][2], PLACES[0][3]);
		int[] n = new int[1];
		TOWNS.set(0, t);
		colonne((town, f, c, base) -> {
			BlockPos before = new BlockPos(f.x(c) + f.side.dx, base + 1, f.z(c) + f.side.dz);
			if (town != t || n[0] > 60 || Linea.di(CityRepository.get().data(), CityRepository.get().index(), f.x(c), f.z(c)).muro.length > 1 || c == 0 || c % 2 != 0 || !(t.getBlockState(before).getBlock() instanceof CuneoBlock) || piega(t, f.x(c), base + 1, f.z(c)) == null) {
				return;
			}
			BlockState was = t.getBlockState(before);
			t.mette(Map.of(before, Blocks.AIR.defaultBlockState()));
			assertNull(piega(t, f.x(c), base + 1, f.z(c)));
			Pieghe.Piega beside = piega(t, f.x(c - 1), base + 1, f.z(c - 1)), over = piega(t, f.x(c), base, f.z(c));
			if (beside != null && Pieghe.corpo(t.getBlockState(new BlockPos(f.x(c - 1), base + 1, f.z(c - 1))))) {
				assertTrue(beside.scoperta(f.side.alongX() ? Direction.EAST : Direction.SOUTH));
			}
			if (over != null) {
				assertTrue(over.scoperta(Direction.UP));
			}
			// a scaffold before the wall, higher up, and the wall stays behind it
			BlockPos high = before.above(5);
			BlockState there = t.getBlockState(high);
			if (!t.getBlockState(new BlockPos(f.x(c), base + 6, f.z(c))).isAir() && !BuiltInRegistries.BLOCK.getKey(t.getBlockState(high.below()).getBlock()).getPath().endsWith("_balcone")) {
				t.mette(Map.of(high, Blocks.SCAFFOLDING.defaultBlockState()));
				assertNull(piega(t, f.x(c), base + 6, f.z(c)));
				// a poster comes forward with the wall it is on
				t.mette(Map.of(high, Blocks.VINE.defaultBlockState()));
				Pieghe.Piega wall = piega(t, f.x(c), base + 6, f.z(c)), leaf = piega(t, high.getX(), high.getY(), high.getZ());
				assertTrue(wall != null && leaf != null && !leaf.nascosto(), "what hangs there stays behind the wall at " + high);
				t.mette(Map.of(high, there));
			}
			t.mette(Map.of(before, was));
			assertNotNull(piega(t, f.x(c), base + 1, f.z(c)));
			n[0]++;
		});
		assertTrue(n[0] > 14, "" + n[0]);
	}

	/** The pieces that hang on walls have a shape that depends on the place: what the game asks of a shape once and for all is as it was. */
	@Test
	void theyStillStopTheRain() {
		List<Block> all = new ArrayList<>(ArrediFeature.all());
		all.add(Materiali.CUNEO);
		all.add(Materiali.RIVESTIMENTO);
		int n = 0;
		List<String> wrong = new ArrayList<>();
		for (Block b : all) {
			if (!b.hasDynamicShape()) {
				continue;
			}
			n++;
			int yes = 0, no = 0, is = 0;
			for (BlockState s : b.getStateDefinition().getPossibleStates()) {
				VoxelShape own = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
				boolean solid = !own.isEmpty() && (own.bounds().getSize() >= 0.7291666666666666 || own.bounds().getYsize() >= 1);
				yes += solid ? 1 : 0;
				no += solid ? 0 : 1;
				is += s.isSolid() ? 1 : 0;
			}
			String name = BuiltInRegistries.BLOCK.getKey(b).getPath();
			if (is > 0 ? yes < no : yes > no) {
				wrong.add(name + " " + yes + "/" + no + " is " + is);
			}
		}
		System.out.println("  pezzi appesi " + n);
		assertEquals(List.of(), wrong);
		assertTrue(n > 40, "" + n);
	}

	/** Who looks out from a balcony stands on it: over its floor, behind its railing. */
	@Test
	void peopleStandOnTheBalconyOneSees() {
		int[] n = new int[2];
		colonne((t, f, c, base) -> {
			for (int y = base + 3; y < base + 16; y++) {
				BlockPos floor = new BlockPos(f.x(c) + f.side.dx, y, f.z(c) + f.side.dz);
				BlockState s = t.getBlockState(floor), rail = t.getBlockState(floor.above());
				String name = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
				Direction looks = Direction.byName(f.side.id);
				if (!name.equals("soletta_balcone") && !name.equals("lastra_balcone") || s.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) != looks || !BuiltInRegistries.BLOCK.getKey(rail.getBlock()).getPath().startsWith("ringhiera")) {
					continue;
				}
				var spot = new it.trapanimafia.world.signals.Premises.Spot(floor.getX(), y + 1, floor.getZ(), f.side.dz < 0 ? 0 : f.side.dx > 0 ? 1 : f.side.dz > 0 ? 2 : 3, false);
				double[] at = Pieghe.posto(spot, floor.getX() + 0.5, floor.getZ() + 0.5);
				double x = at[0] - floor.getX(), z = at[1] - floor.getZ();
				VoxelShape under = Pieghe.spazio(t, floor, s, s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
				assertTrue(under.toAabbs().stream().anyMatch(b -> b.maxY > 0.9 && b.minX <= x && b.maxX >= x && b.minZ <= z && b.maxZ >= z), "nothing under the feet at " + floor + " " + x + "," + z + " " + s + " " + f.side + " " + (f.linea(c, 0) - f.faccia(c)) + " " + (f.linea(c, 1) - f.faccia(c)) + " " + under.toAabbs());
				double line = ((f.linea(c, 0) + f.linea(c, 1)) / 2 - f.faccia(c)) * (f.side.dx + f.side.dz), out = f.side.alongX() ? (z - (f.side.dz > 0 ? 0 : 1)) * f.side.dz : (x - (f.side.dx > 0 ? 0 : 1)) * f.side.dx;
				assertTrue(out > line + 0.3 && out < line + 0.75, "not in the middle of the balcony at " + floor + ": " + out + " of a wall at " + line);
				n[0]++;
			}
		});
		System.out.println("  balconi " + n[0]);
		assertTrue(n[0] > 40, "" + n[0]);
	}

	/** What it costs to ask of every block of a section whether it moves, and where to: a section is built in some milliseconds. */
	@Test
	void itCostsLittle() {
		Town t = TOWNS.get(0);
		int[] q = PLACES[0];
		double ms = 0;
		int sections = 0;
		for (int turn = 0; turn < 6; turn++) { // the first times the machine warms up
			long t0 = System.nanoTime();
			sections = 0;
			for (int cz = (q[1] >> 4) + 1; cz < q[3] >> 4; cz++) {
				for (int cx = (q[0] >> 4) + 1; cx < q[2] >> 4; cx++) {
					for (int cy = 4; cy < 6; cy++) {
						sections++;
						for (int k = 0; k < 4096; k++) {
							BlockPos p = new BlockPos((cx << 4) + (k & 15), (cy << 4) + (k >> 8), (cz << 4) + (k >> 4 & 15));
							BlockState s = t.getBlockState(p);
							if (!s.isAir()) {
								Pieghe.di(t, p.getX(), p.getY(), p.getZ(), s);
							}
						}
					}
				}
			}
			ms = (System.nanoTime() - t0) / 1e6 / sections;
		}
		System.out.printf("  %d sezioni, %.2f ms l'una per sapere che cosa si sposta%n", sections, ms);
		assertTrue(ms < 5, "" + ms);
	}

	@Test
	void theTrialIsAStretchOfTheCorso() {
		try {
			Linea.dove(Linea.Dove.PROVA);
			CityRepository.Loaded l = CityRepository.get();
			int in = 0, out = 0;
			for (int z = 100; z < 320; z++) {
				for (int x = -640; x < -340; x++) {
					if (Linea.di(l.data(), l.index(), x, z) != null) {
						if (x >= Linea.PROVA[0] - 30 && x <= Linea.PROVA[2] + 30 && z >= Linea.PROVA[1] - 30 && z <= Linea.PROVA[3] + 30) {
							in++;
						} else {
							out++;
						}
					}
				}
			}
			System.out.println("  colonne della prova " + in);
			assertTrue(in > 1_000 && out == 0, in + " " + out);
			Linea.dove(Linea.Dove.NO);
			assertNull(Linea.di(l.data(), l.index(), -479, 207));
		} finally {
			Linea.dove(Linea.Dove.TUTTO);
		}
	}
}
