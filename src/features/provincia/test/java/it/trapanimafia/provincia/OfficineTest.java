package it.trapanimafia.provincia;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.provincia.Officine.Officina;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The garages of the towns [NC3-126]. */
class OfficineTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** How many garages the map has in a town, within a walk of its middle. */
	private static long diMappa(Comuni.Profilo c, CityRepository.Loaded data) {
		return data.data().pois().stream().filter(p -> p.kind() == PoiKind.CAR_REPAIR).filter(p -> Objects.equals(Comuni.at(p.blockX(), p.blockZ()), c)).count();
	}

	/** Whether one can stand there: level free ground, off the street and out of the way of the coaches, and before the free bay an open way to a street, for a car. */
	private static boolean libera(CityRepository.Loaded data, Officina o) {
		int[] r = Officine.tra(o, 0, -1, Officine.FRONTE - 1, Officine.FONDO - 1);
		if (OpenGround.level(data.data(), data.index(), r[0] - 1, r[1] - 1, r[2] + 1, r[3] + 1, OpenGround.Where.ANYWHERE) == Integer.MIN_VALUE) {
			return false;
		}
		for (int a : data.index().areas(r[0], r[1], r[2], r[3])) { // never in a square, on a quay
			var kind = data.data().areas().get(a).kind();
			if ((kind == it.trapanimafia.world.city.CityEnums.AreaKind.PEDESTRIAN || kind == it.trapanimafia.world.city.CityEnums.AreaKind.PIER || kind == it.trapanimafia.world.city.CityEnums.AreaKind.HARBOUR)
					&& data.data().areas().get(a).shape().containsBlock(o.x(), o.z())) {
				return false;
			}
		}
		for (int x = r[0]; x <= r[2]; x++) { // nor on a street, not even one without a name
			for (int z = r[1]; z <= r[3]; z++) {
				int road = it.trapanimafia.world.StreetLevels.pick(data.data(), data.index(), x, z, true).road();
				if (road >= 0 && it.trapanimafia.world.StreetLevels.carriageway(data.data().roads().get(road))) {
					return false;
				}
			}
		}
		for (int x = r[0]; x <= r[2]; x += 3) {
			for (int z = r[1]; z <= r[3]; z += 3) {
				CityLocator.StreetHit near = CityLocator.nearestStreet(data, x, z, 24);
				if (near != null && near.distance() < near.road().widthDm() / 20.0 + 1.5) {
					return false;
				}
			}
		}
		for (Fermate.Fermata f : Fermate.all()) {
			if (Math.hypot(f.x() - o.x(), f.z() - o.z()) < 24) {
				return false;
			}
		}
		for (int k = 2; k <= 16; k++) {
			int[] before = Officine.punto(o, 2, -k);
			CityLocator.StreetHit near = CityLocator.nearestStreet(data, before[0], before[1], 12);
			if (near != null && near.distance() < near.road().widthDm() / 20.0 && near.road().widthDm() >= 45) {
				int[] way = Officine.tra(o, Officine.LIBERA_DA, -k, Officine.LIBERA_A, -1);
				int y = OpenGround.level(data.data(), data.index(), way[0], way[1], way[2], way[3], OpenGround.Where.ANYWHERE);
				return y != Integer.MIN_VALUE && y == CityTerrain.streetY(o.x(), o.z());
			}
		}
		return false;
	}

	/** Looks in each town that has none for the ground of one, and writes them; only when asked. */
	@Test
	void theSheds() throws IOException {
		if (System.getenv("TRAPANI_OFFICINE") == null) {
			return;
		}
		List<String> out = Comuni.all().parallelStream().filter(c -> !c.id().equals("trapani")).map(c -> {
			int[] m = Piazze.centro(c.id());
			it.trapanimafia.arredi.Town town = new it.trapanimafia.arredi.Town(Map.of());
			CityRepository.Loaded data = CityRepository.over(m[0] - 1_300, m[1] - 1_300, m[0] + 1_300, m[1] + 1_300);
			long has = diMappa(c, data);
			Officina best = null;
			for (int reach = 110; has == 0 && best == null && reach < 1_100; reach += 20) { // in rings, the nearest to the middle but not in the square
				for (int a = 0; a < reach * 3 && best == null; a++) {
					double t = Math.PI * 2 * a / (reach * 3);
					int x = m[0] + (int) (Math.cos(t) * (reach + a % 20)), z = m[1] + (int) (Math.sin(t) * (reach + a % 20));
					for (int way = 0; way < 4 && best == null; way++) {
						Officina o = new Officina(c.id(), x, z, way);
						if (Objects.equals(Comuni.at(x, z), c) && libera(data, o) && town.ciSta(data, Officine.blocchi(o))) {
							best = o;
						}
					}
				}
			}
			System.out.println("OFFICINA " + c.id() + " mappa " + has + " " + (best == null ? "-" : best + " a " + Math.round(Math.hypot(best.x() - m[0], best.z() - m[1]))));
			return best == null ? null : String.format(java.util.Locale.ROOT, "\t[\"%s\", %d, %d, %d]", c.id(), best.x(), best.z(), best.way());
		}).filter(Objects::nonNull).sorted().toList();
		Files.createDirectories(Path.of("src/features/provincia/main/resources/data/trapani_mafia/provincia"));
		Files.writeString(Path.of("src/features/provincia/main/resources/data/trapani_mafia/provincia/officine.json"), "[\n" + String.join(",\n", out) + "\n]\n");
	}

	/** Each stands on free ground, a car comes in from the street, one walks to the bench; its hours are those of a garage. */
	@Test
	void oneBringsTheCar() {
		assertTrue(Officine.tutte().size() >= 6, "" + Officine.tutte().keySet());
		for (Officina o : Officine.tutte().values()) {
			assertNotNull(Comuni.of(o.comune()), o.comune());
			assertEquals(o.comune(), Comuni.at(o.x(), o.z()).id());
			CityRepository.Loaded data = CityRepository.over(o.x() - 40, o.z() - 40, o.x() + 40, o.z() + 40);
			assertTrue(libera(data, o), o.comune());
			Map<BlockPos, BlockState> blocks = Officine.blocchi(o);
			int y = CityTerrain.streetY(o.x(), o.z()) + 1;
			// the free bay: three blocks high and four wide, as deep as a car is long
			for (int u = Officine.LIBERA_DA + 1; u <= Officine.LIBERA_A; u++) {
				for (int v = -1; v < 3; v++) {
					for (int k = 0; k < 3; k++) {
						int[] at = Officine.punto(o, u, v);
						BlockState b = blocks.get(new BlockPos(at[0], y + k, at[1]));
						assertTrue(b == null || b.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() || k == 0 && b.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(net.minecraft.core.Direction.Axis.Y) < 0.1, o.comune() + " " + u + " " + v + " " + b);
					}
				}
			}
			Set<Long> inside = new HashSet<>(), seen = new HashSet<>();
			Officine.dentro(o).forEach(c -> inside.add((long) c[0] << 32 | c[1] & 0xFFFFFFFFL));
			ArrayDeque<int[]> queue = new ArrayDeque<>();
			queue.add(Officine.punto(o, 2, -2));
			while (!queue.isEmpty()) {
				int[] c = queue.poll();
				for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					int x = c[0] + d[0], z = c[1] + d[1];
					long k = (long) x << 32 | z & 0xFFFFFFFFL;
					boolean free = true;
					for (int h = 0; h < 2; h++) {
						BlockState b = blocks.get(new BlockPos(x, y + h, z));
						free &= b == null || b.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() || b.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(net.minecraft.core.Direction.Axis.Y) < 0.1;
					}
					if (inside.contains(k) && free && seen.add(k)) {
						queue.add(new int[] {x, z});
					}
				}
			}
			for (int u : new int[] {3, 4}) {
				int[] bench = Officine.punto(o, u, 5);
				assertTrue(seen.contains((long) bench[0] << 32 | bench[1] & 0xFFFFFFFFL), o.comune() + ": one reaches the bench");
			}
		}
		long monday = 0;
		while (it.trapanimafia.core.CityCalendar.weekday(monday) != 0 || it.trapanimafia.core.CityCalendar.holiday(monday)) {
			monday++;
		}
		assertTrue(Officine.aperta(monday, 9) && Officine.aperta(monday, 17));
		assertFalse(Officine.aperta(monday, 14) || Officine.aperta(monday, 20));
	}
}
