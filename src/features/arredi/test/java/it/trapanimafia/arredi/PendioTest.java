package it.trapanimafia.arredi;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.Pendio;
import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.gen.Linea;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The streets that climb as slopes (phase 32-bis [NC2-13]): one height for one corner, no cracks, and walls that stay walls. */
class PendioTest {
	/** A street of the slope of Erice that climbs eighteen metres in a hundred. */
	private static final int[] QUI = Pendio.PROVA;
	private static Town town;

	@BeforeAll
	static void build() throws Exception {
		GameBlocks.containers();
		Pendio.dove(Linea.Dove.TUTTO);
		town = new Town(QUI[0], QUI[1], QUI[2], QUI[3]);
	}

	@AfterAll
	static void back() {
		Pendio.dove(Linea.Dove.PROVA);
	}

	/** The uppermost paving of a column about the level of the street; null where there is none. */
	private static BlockPos cima(Town t, int x, int z) {
		int y = CityTerrain.streetY(x, z);
		for (int up = 2; up >= -1; up--) {
			BlockPos p = new BlockPos(x, y + up, z);
			if (Pendio.puo(t.getBlockState(p)) && !Pendio.puo(t.getBlockState(p.above()))) {
				return p;
			}
		}
		return null;
	}

	/** The four corners of a paving, over the sea. */
	private static float[] quote(Town t, BlockPos p) {
		BlockState s = t.getBlockState(p);
		float[] c = Pendio.angoli(t, p.getX(), p.getY(), p.getZ(), s), out = new float[4];
		for (int k = 0; k < 4; k++) {
			out[k] = p.getY() + (c == null ? (float) Pendio.alto(s) : c[k]);
		}
		return out;
	}

	private static boolean basso(BlockState s) {
		return StradaBlock.low(s);
	}

	@Test
	void oneCornerOneHeight() {
		int leaning = 0, joints = 0, odd = 0;
		double far = 0;
		for (int z = QUI[1] + 3; z < QUI[3] - 3; z++) {
			for (int x = QUI[0] + 3; x < QUI[2] - 3; x++) {
				BlockPos p = cima(town, x, z);
				if (p == null) {
					continue;
				}
				BlockState s = town.getBlockState(p);
				float[] a = quote(town, p);
				boolean leans = Pendio.angoli(town, x, p.getY(), z, s) != null;
				leaning += leans ? 1 : 0;
				for (float h : a) {
					far = Math.max(far, Math.abs(h - p.getY() - Pendio.alto(s)));
				}
				for (Direction d : new Direction[] {Direction.EAST, Direction.SOUTH}) {
					BlockPos q = cima(town, x + d.getStepX(), z + d.getStepZ());
					if (q == null) {
						continue;
					}
					BlockState o = town.getBlockState(q);
					double step = Math.abs(p.getY() + Pendio.alto(s) - q.getY() - Pendio.alto(o));
					boolean kerb = basso(s) && StradaBlock.high(o) == 1 && !StradaBlock.slope(o) || basso(o) && StradaBlock.high(s) == 1 && !StradaBlock.slope(s);
					if (step > 0.5626 || kerb || !Pendio.puo(o)) {
						continue;
					}
					float[] b = quote(town, q);
					int i = d == Direction.EAST ? 1 : 2, j = 3;
					if ((Math.abs(a[i] - b[0]) > 2e-3 || Math.abs(a[j] - b[d == Direction.EAST ? 2 : 1]) > 2e-3) && (step > 0.3126 || s.getBlock() instanceof net.minecraft.world.level.block.SlabBlock || o.getBlock() instanceof net.minecraft.world.level.block.SlabBlock)) {
						odd++; // a row of half steps that ends against the grass, a corner so steep that a step stays
						continue;
					}
					assertEquals(a[i], b[0], 2e-3, "a crack between " + p + " " + s + " and " + q + " " + o);
					assertEquals(a[j], b[d == Direction.EAST ? 2 : 1], 2e-3, "a crack between " + p + " " + s + " and " + q + " " + o);
					joints++;
				}
			}
		}
		System.out.printf("  pavimenti inclinati %d, giunti %d (%d gradini rimasti negli angoli), lo scarto piu' grande %.3f%n", leaning, joints, odd, far);
		assertTrue(odd * 100 < joints, odd + " of " + joints);
		assertTrue(leaning > 500 && joints > 3_000, leaning + " " + joints);
		assertTrue(far <= 0.502, "" + far);
	}

	/** Along the middle of the street the ground goes up a little at a time: no more jumps of a quarter of a block. */
	@Test
	void theWheelsFeelNoStep() {
		int steps = 0, jumps = 0;
		double worst = 0, blocks = 0;
		var city = it.trapanimafia.world.CityRepository.at(QUI[0], QUI[1]);
		for (int r : city.index().roads(QUI[0] + 8, QUI[1] + 8, QUI[2] - 8, QUI[3] - 8)) {
			var road = city.data().roads().get(r);
			if (!java.util.Set.of("RESIDENTIAL", "TERTIARY", "SECONDARY", "PRIMARY", "UNCLASSIFIED").contains(road.kind().name())) {
				continue;
			}
			double before = Double.NaN, was = Double.NaN;
			for (int k = 1; k < road.line().size(); k++) {
				double ax = road.line().x(k - 1) / 10.0, az = road.line().z(k - 1) / 10.0, bx = road.line().x(k) / 10.0, bz = road.line().z(k) / 10.0, l = Math.hypot(bx - ax, bz - az);
				for (double a = 0; a < l; a += 0.05) {
					double x = ax + (bx - ax) * a / l, z = az + (bz - az) * a / l;
					BlockPos p = x < QUI[0] + 4 || x > QUI[2] - 4 || z < QUI[1] + 4 || z > QUI[3] - 4 ? null : cima(town, (int) Math.floor(x), (int) Math.floor(z));
					if (p == null) {
						before = was = Double.NaN;
						continue;
					}
					BlockState s = town.getBlockState(p);
					double h = p.getY() + Pendio.sotto(town, x, p.getY(), z, s), raw = p.getY() + Pendio.alto(s);
					if (!Double.isNaN(before)) {
						jumps += Math.abs(h - before) > 0.05 ? 1 : 0;
						if (Math.abs(h - before) <= 0.05) {
							worst = Math.max(worst, Math.abs(h - before));
						}
						blocks = Math.max(blocks, Math.abs(raw - was));
						steps++;
					}
					before = h;
					was = raw;
				}
			}
		}
		System.out.printf("  %d passi di cinque centimetri: il salto piu' grande %.3f, sui blocchi %.3f; gradini rimasti %d%n", steps, worst, blocks, jumps);
		assertTrue(steps > 2_000 && blocks > 0.2 && jumps * 400 < steps, steps + " " + blocks + " " + worst + " " + jumps);
	}

	@Test
	void wallsKerbsAndCobblesStay() {
		Map<BlockPos, BlockState> b = new HashMap<>();
		BlockState whole = Materiali.MARCIAPIEDE.defaultBlockState(), low = StradaBlock.at(Materiali.ASFALTO.defaultBlockState(), StradaBlock.LOW);
		int x = 3800, z = 0, y = 200;
		for (int dx = -1; dx <= 5; dx++) {
			for (int dz = -1; dz <= 5; dz++) {
				b.put(new BlockPos(x + dx, y, z + dz), dx < 2 ? low : whole);
				b.put(new BlockPos(x + dx, y + 1, z + dz), Blocks.AIR.defaultBlockState());
			}
		}
		town.mette(b);
		// a carriageway beside its pavement, all on a level: nothing leans
		assertNull(Pendio.angoli(town, x + 1, y, z + 2, low));
		assertNull(Pendio.angoli(town, x + 2, y, z + 2, whole));
		// a terrace a block and a half over the street: its wall stays
		town.mette(Map.of(new BlockPos(x + 3, y + 1, z + 2), StradaBlock.at(whole, 1), new BlockPos(x + 3, y + 1, z + 3), whole, new BlockPos(x + 3, y + 2, z + 3), StradaBlock.at(whole, 1)));
		float[] slope = Pendio.angoli(town, x + 3, y + 1, z + 2, StradaBlock.at(whole, 1)), high = Pendio.angoli(town, x + 3, y + 2, z + 3, StradaBlock.at(whole, 1));
		assertNotNull(slope);
		assertTrue(slope[2] <= 0.5 && slope[3] <= 0.5, "the street goes up the wall");
		assertTrue(high == null || Math.min(Math.min(high[0], high[1]), Math.min(high[2], high[3])) > 0.4, "the terrace comes down the wall");
		// the cobbles of Erice go up by steps
		BlockState cobble = StradaBlock.at(Materiali.CIOTTOLI.defaultBlockState(), 1);
		town.mette(Map.of(new BlockPos(x, y + 1, z), cobble));
		assertNull(Pendio.angoli(town, x, y + 1, z, cobble));
	}
}
