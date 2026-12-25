package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.OpenGround;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cabins of the stations without a building [VF-32]. */
class ModuloTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** The stations and the posts in a yard. */
	private static List<Sedi.Sede> cortili() {
		return Sedi.con(Presidi.tutti()).stream().filter(s -> !s.mappa()).toList();
	}

	/** Whether a cabin can stand there: level free ground, off the street, away from the trucks and from the board. */
	private static boolean libero(CityRepository.Loaded data, Sedi.Sede s, Modulo.Dove d) {
		int[] r = Modulo.pianta(d);
		if (OpenGround.level(data.data(), data.index(), r[0] - 1, r[1] - 1, r[2] + 1, r[3] + 1, OpenGround.Where.ANYWHERE) == Integer.MIN_VALUE) {
			return false;
		}
		for (int x = r[0]; x <= r[2]; x += 4) {
			for (int z = r[1]; z <= r[3]; z += 3) {
				CityLocator.StreetHit near = Posto.via(data, x, z, 24);
				if (near != null && near.distance() < near.road().widthDm() / 20.0 + 1.5) {
					return false;
				}
			}
		}
		for (Rimessa.Presenza p : Rimessa.presenze(s, 12)) {
			boolean along = Math.abs(p.yaw()) > 45 && Math.abs(p.yaw()) < 135;
			double w = along ? 5.4 : 2.4, l = along ? 2.4 : 5.4;
			if (p.x() + w > r[0] - 1 && p.x() - w < r[2] + 2 && p.z() + l > r[1] - 1 && p.z() - l < r[3] + 2) {
				return false;
			}
		}
		return !(s.bx() >= r[0] - 2 && s.bx() <= r[2] + 2 && s.bz() >= r[1] - 2 && s.bz() <= r[3] + 2);
	}

	/** Looks by each yard for the ground of its cabin, and writes them; only when asked. */
	@Test
	void theCabins() throws IOException {
		if (System.getenv("TRAPANI_MODULI") == null) {
			return;
		}
		List<String> out = cortili().parallelStream().map(s -> {
			CityRepository.Loaded data = CityRepository.over(s.x() - 130, s.z() - 130, s.x() + 130, s.z() + 130);
			it.trapanimafia.arredi.Town town = new it.trapanimafia.arredi.Town(Map.of());
			Modulo.Dove best = null;
			double least = Double.MAX_VALUE;
			for (int round = 0; round < 6 && best == null; round++) { // near, then farther; then the small one
				int reach = new int[] {36, 72, 36, 72, 108, 108}[round];
				boolean small = round == 2 || round == 3 || round == 5;
				for (int k = 0; k < (2 * reach + 1) * (2 * reach + 1) * 4; k++) {
					int dx = k / 4 % (2 * reach + 1) - reach, dz = k / 4 / (2 * reach + 1) - reach, way = k & 3;
					{
						Modulo.Dove d = new Modulo.Dove(s.bx() + dx, s.bz() + dz, way, small);
						int[] before = Modulo.punto(d, d.porta(), -4);
						// near the board, with its door towards the truck
						double cost = Math.hypot(dx, dz) + 0.4 * Math.hypot(before[0] - s.mx(), before[1] - s.mz());
						if (cost < least && libero(data, s, d) && town.ciSta(data, Modulo.blocchi(d))) {
							least = cost;
							best = d;
						}
					}
				}
			}
			System.out.println("MODULO " + s.id() + " " + best + (best == null ? "" : " a " + Math.round(Math.hypot(best.x() - s.bx(), best.z() - s.bz())) + " blocchi dalla bacheca"));
			return best == null ? null : String.format(java.util.Locale.ROOT, "\t[\"%s\", %d, %d, %d%s]", s.id(), best.x(), best.z(), best.way(), best.piccolo() ? ", 1" : "");
		}).filter(java.util.Objects::nonNull).sorted().toList();
		Files.writeString(Path.of("src/features/provincia/main/resources/data/trapani_mafia/pompieri/moduli.json"), "[\n" + String.join(",\n", out) + "\n]\n");
	}

	/** Each stands on free ground by its station; one walks in through the door, to the desk and to every free column. */
	@Test
	void oneGoesIn() {
		int with = 0;
		for (Sedi.Sede s : cortili()) {
			Modulo.Dove d = Modulo.di(s);
			if (d == null) {
				continue;
			}
			with++;
			CityRepository.Loaded data = CityRepository.over(s.x() - 130, s.z() - 130, s.x() + 130, s.z() + 130);
			assertTrue(libero(data, s, d), s.id());
			Map<BlockPos, BlockState> blocks = Modulo.blocchi(d);
			int y = CityTerrain.standY(d.x(), d.z());
			for (BlockPos p : blocks.keySet()) {
				assertTrue(p.getY() >= y && p.getY() <= y + 3, s.id());
				assertEquals(y, CityTerrain.standY(p.getX(), p.getZ()), s.id() + ": level ground");
			}
			Set<Long> seen = new HashSet<>();
			ArrayDeque<int[]> queue = new ArrayDeque<>();
			queue.add(Modulo.punto(d, d.porta(), -1));
			Set<Long> inside = new HashSet<>();
			Modulo.dentro(d).forEach(c -> inside.add((long) c[0] << 32 | c[1] & 0xFFFFFFFFL));
			while (!queue.isEmpty()) {
				int[] c = queue.poll();
				for (int[] o : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					int x = c[0] + o[0], z = c[1] + o[1];
					long k = (long) x << 32 | z & 0xFFFFFFFFL;
					boolean free = true;
					for (int h = 0; h < 2; h++) {
						BlockState b = blocks.get(new BlockPos(x, y + h, z));
						free &= b == null || b.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() || b.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(net.minecraft.core.Direction.Axis.Y) < 0.2;
					}
					if (inside.contains(k) && free && seen.add(k)) {
						queue.add(new int[] {x, z});
					}
				}
			}
			assertTrue(seen.size() >= (d.piccolo() ? 6 : 13), s.id() + ": " + seen.size() + " columns to walk on");
			int[] radio = Modulo.radio(d);
			assertTrue(List.of(new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}).stream().anyMatch(o -> seen.contains((long) (radio[0] + o[0]) << 32 | radio[1] + o[1] & 0xFFFFFFFFL)), s.id() + ": the chair is reached");
		}
		System.out.println("  moduli: " + with + " su " + cortili().size() + " sedi in un piazzale, " + new ArrayList<>(Modulo.tutti().keySet()));
		assertEquals(cortili().size(), with, "every station in a yard has its cabin");
	}
}
