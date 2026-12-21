package it.trapanimafia.arredi;

import it.trapanimafia.provincia.ChiusureInStrada;
import it.trapanimafia.provincia.ChiusureInStrada.Posto;
import it.trapanimafia.provincia.Strade.Causa;
import it.trapanimafia.provincia.Tratte;
import it.trapanimafia.vehicles.TrafficDirector;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The closed roads of the bulletin on the real roads (phase 20 [PV-5, PV-7]): every stretch has a place, what is put there finds its room, the cars turn back or wait. */
class ChiusureInStradaTest {
	private static PalettedContainerFactory containers;

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
	}

	private static Town town(Posto p) {
		Map<Long, ProtoChunk> chunks = new HashMap<>();
		int x = (int) p.x(), z = (int) p.z();
		for (int cx = x - 76 >> 4; cx <= x + 76 >> 4; cx++) {
			for (int cz = z - 76 >> 4; cz <= z + 76 >> 4; cz++) {
				ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
				int bx = cx << 4, bz = cz << 4;
				CityChunkBuilder.build(chunk, CityRepository.over(bx - 4, bz - 4, bx + 19, bz + 19));
				chunks.put(Town.key(cx, cz), chunk);
			}
		}
		return new Town(chunks);
	}

	@Test
	void everyStretchHasItsPlace() {
		List<Tratte.Tratta> all = Tratte.all();
		int tried = 0, found = 0;
		Map<Causa, List<Posto>> places = new TreeMap<>();
		List<String> without = new ArrayList<>();
		for (int i = 0; i < all.size(); i += 1) {
			Tratte.Tratta t = all.get(i);
			for (Causa c : Causa.values()) {
				tried++;
				Posto p = ChiusureInStrada.trova(t, c, i % 2 == 0, 100 + i);
				if (p == null) {
					without.add(t.id() + "/" + c);
					continue;
				}
				found++;
				places.computeIfAbsent(c, k -> new ArrayList<>()).add(p);
				assertTrue(Math.hypot(p.x() - t.x(), p.z() - t.z()) < t.metri() + 3000, "a place of its own stretch");
			}
		}
		System.out.println("tratte " + all.size() + ", posti trovati " + found + " su " + tried + ", senza: " + without);
		assertTrue(found > tried * 0.97, found + " of " + tried);

		places.get(Causa.FRANA).stream().sorted(java.util.Comparator.comparingDouble(p -> -ChiusureInStrada.climb(p))).limit(14)
				.forEach(p -> System.out.printf("sotto il pendio: %s a %.0f,%.0f, %.0f blocchi, %s%n", p.tratta(), p.x(), p.z(), ChiusureInStrada.climb(p), Tratte.of(p.tratta()).comune()));

		// what is put there, on the real ground
		Map<String, int[]> pieces = new TreeMap<>();
		for (Causa c : Causa.values()) {
			List<Posto> some = places.get(c);
			for (int k = 0; k < 4; k++) {
				Posto p = some.get(k * (some.size() - 1) / 3);
				Town town = town(p);
				int main = 0;
				for (SetUps.SetUp u : ChiusureInStrada.cose(p)) {
					BlockState first = u.blocks().get().values().stream().findFirst().orElse(null);
					assertTrue(first != null, u.id());
					String what = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(first.getBlock()).getPath();
					boolean up = town.raise(u);
					pieces.computeIfAbsent(what, n -> new int[2])[up ? 0 : 1]++;
					if (!up) {
						System.out.println("  " + u.id() + " non ci sta: " + why(town, u.blocks().get()));
					}
					if (up && (u.id().endsWith("frana") || u.id().endsWith("acqua") || u.id().endsWith("scavo"))) {
						main++;
					}
				}
				System.out.printf("%s %s %s a %.0f,%.0f mezza %.1f: %s%n", c, p.tratta(), p.chiusa() ? "chiusa" : "alternata", p.x(), p.z(), p.half(), main == 1 ? "si vede" : "NON SI VEDE");
				drives(p);
			}
		}
		pieces.forEach((what, n) -> System.out.println(what + ": " + n[0] + " su " + (n[0] + n[1])));
		int up = pieces.values().stream().mapToInt(n -> n[0]).sum(), down = pieces.values().stream().mapToInt(n -> n[1]).sum();
		assertTrue(up > 4 * down, up + " up, " + down + " without room");
	}

	/** What is in the way of something. */
	static String why(Town town, Map<net.minecraft.core.BlockPos, BlockState> blocks) {
		Map<String, Integer> out = new TreeMap<>();
		int low = blocks.keySet().stream().mapToInt(net.minecraft.core.BlockPos::getY).min().orElse(0);
		blocks.forEach((at, state) -> {
			BlockState there = town.getBlockState(at), under = town.getBlockState(at.below());
			if (!there.canBeReplaced() || !there.getFluidState().isEmpty()) {
				out.merge("c'e' " + there, 1, Integer::sum);
			} else if (at.getY() == low && !under.isFaceSturdy(town, at.below(), net.minecraft.core.Direction.UP)) {
				out.merge("sotto " + under, 1, Integer::sum);
			}
		});
		return out.toString();
	}

	/** Goes along the road from both sides, as a car of the traffic asks. */
	private static void drives(Posto p) {
		List<Posto> only = List.of(p);
		double[] mid = {p.x(), p.z()};
		double[] xs = p.xs(), zs = p.zs(), along = p.along();
		for (int way = 1; way >= -1; way -= 2) {
			boolean shut = false, aside = false, red = false, green = false;
			for (double a = -55; a <= 0; a += 1) {
				double s = Math.clamp(p.at() + a * way, 0, along[along.length - 1]);
				int i = 1;
				while (i < along.length - 1 && along[i] < s) {
					i++;
				}
				double d = along[i] - along[i - 1], ux = (xs[i] - xs[i - 1]) / d, uz = (zs[i] - zs[i - 1]) / d, x = xs[i - 1] + ux * (s - along[i - 1]), z = zs[i - 1] + uz * (s - along[i - 1]);
				for (long t = 0; t < 60; t += 3) {
					int o = ChiusureInStrada.obstacle(only, x - uz * way * p.half() / 2, z + ux * way * p.half() / 2, ux * way, uz * way, t);
					if (a < -45) {
						assertEquals(TrafficDirector.LIBERO, o, "far from it one goes");
					}
					shut |= o == TrafficDirector.CHIUSO;
					aside |= o == TrafficDirector.ALTRA_META;
					red |= o == TrafficDirector.ROSSO;
					green |= o == TrafficDirector.LIBERO;
				}
			}
			assertTrue(green);
			assertEquals(p.chiusa(), shut, "a closed road turns the cars back");
			assertEquals(!p.chiusa(), red, "one way at a time has its light");
			assertEquals(!p.chiusa() && way == p.side(), aside, "who has their half taken goes by on the other");
		}
		assertTrue(mid[0] == p.x());
	}
}
