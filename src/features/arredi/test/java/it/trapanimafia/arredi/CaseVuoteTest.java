package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.provincia.CaseVuote;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.live.Habits;
import it.trapanimafia.world.live.LotLife;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shut houses of the real towns (phase 20 [PV-16, PV-35]): as many as the people who are missing, always the same ones, and by the sea open in summer; the boards where there is room. */
class CaseVuoteTest {
	private static PalettedContainerFactory containers;

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
	}

	@AfterAll
	static void asItWas() {
		LotLife.vuoti = null;
	}

	private static Fermate.Fermata stop(String town) {
		return Fermate.all().stream().filter(f -> f.comune().equals(town)).findFirst().orElseThrow();
	}

	/** Of the homes round a place, how many nobody opens on a day; and how many shops. */
	private static double[] shut(StatoProvincia s, int x, int z, int round, long day, Set<String> which) {
		LotLife.vuoti = CaseVuote.di(s);
		CityRepository.Loaded data = CityRepository.at(x, z);
		int homes = 0, empty = 0, shops = 0, down = 0, known = 0, open = 0;
		for (int b : data.index().buildings(x - round, z - round, x + round, z + round)) {
			Building bd = data.data().buildings().get(b);
			for (int li = 0; li < bd.lots().size(); li++) {
				LotLife life = LotLife.of(data.data(), data.index(), b, li);
				Set<Integer> units = new HashSet<>();
				boolean shop = false;
				for (LotLife.Piece p : life.pieces) {
					if (life.home(p)) {
						units.add(p.unit);
					}
					shop |= p.thing == LotLife.Thing.ROLLER;
				}
				var place = it.trapanimafia.world.gen.Houses.business(data.data(), data.index(), b, li);
				if (place != null && it.trapanimafia.world.guide.Orari.open(place.kind(), 8, 19.5) && life.pieces.stream().anyMatch(p -> p.thing == LotLife.Thing.SIGN || p.thing == LotLife.Thing.ROLLER)) {
					open += life.pieces.stream().filter(p -> p.thing == LotLife.Thing.SIGN || p.thing == LotLife.Thing.ROLLER).anyMatch(p -> life.wanted(p, new LotLife.Moment(day - Math.floorMod(day, 7L) + 1, 19.5, false), null, false)) ? 1 : 0;
					known++;
				}
				for (int unit : units) {
					homes++;
					if (life.familyOf(unit, day) == Habits.Family.EMPTY) {
						empty++;
						which.add(bd.osmRef() + "/" + li + "/" + unit);
					}
				}
				shops += shop ? 1 : 0;
				down += shop && life.shut(day) ? 1 : 0;
			}
		}
		return new double[] {homes, empty / (double) Math.max(1, homes), shops, down / (double) Math.max(1, shops), known, open};
	}

	@Test
	void asManyAsThoseWhoLeft() {
		StatoProvincia s = StatoProvincia.nuovo(36);
		var v = s.demografia.paesi.get("vita");
		Fermate.Fermata f = stop("vita");
		Set<String> before = new HashSet<>(), after = new HashSet<>();
		v.case_ = 300;
		double[] n = shut(s, f.x(), f.z(), 130, 36, before);
		System.out.printf("Vita: %.0f case, chiuse %.0f%% (dovute 30%%), %.0f botteghe, con la serranda giu' %.0f%% (dovute %.0f%%)%n", n[0], n[1] * 100, n[2], n[3] * 100, v.botteghe / 10);
		assertTrue(n[0] > 150 && Math.abs(n[1] - 0.32) < 0.09, "the homes: " + n[1]);
		v.case_ = 420;
		double more = shut(s, f.x(), f.z(), 130, 37, after)[1];
		assertTrue(more > n[1] + 0.05, "when others leave, others shut: " + more);
		assertTrue(after.containsAll(before), "those that were shut stay shut");
	}

	@Test
	void bySeaTheyOpenInSummer() {
		StatoProvincia s = StatoProvincia.nuovo(44);
		Fermate.Fermata f = stop("san_vito_lo_capo");
		double[] winter = shut(s, f.x(), f.z(), 110, 22, new HashSet<>()), summer = shut(s, f.x(), f.z(), 110, 44, new HashSet<>());
		System.out.printf("San Vito: %.0f case, chiuse d'inverno %.0f%%, ad agosto %.0f%%; %.0f botteghe, con la serranda giu' d'inverno %.0f%%, ad agosto %.0f%%%n", winter[0], winter[1] * 100, summer[1] * 100, winter[2], winter[3] * 100, summer[3] * 100);
		assertTrue(winter[1] > summer[1] + 0.15, "the holiday homes");
		System.out.printf("  dei %.0f luoghi della mappa con insegna o serranda sono aperti alle 19:30 %.0f d'inverno e %.0f ad agosto%n", winter[4], winter[5], summer[5]);
		assertTrue(winter[5] < summer[5], "the places of the season");
	}

	@Test
	void whatHangsOnThem() {
		StatoProvincia s = StatoProvincia.nuovo(36);
		int houses = 0, boards = 0, planks = 0;
		for (String town : List.of("vita", "salemi", "partanna", "favignana")) {
			Fermate.Fermata f = stop(town);
			int x0 = Math.floorDiv(f.x(), 128) * 128, z0 = Math.floorDiv(f.z(), 128) * 128;
			Map<Long, ProtoChunk> chunks = new HashMap<>();
			for (int cx = x0 - 16 >> 4; cx <= x0 + 144 >> 4; cx++) {
				for (int cz = z0 - 16 >> 4; cz <= z0 + 144 >> 4; cz++) {
					ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
					CityChunkBuilder.build(chunk, CityRepository.over((cx << 4) - 4, (cz << 4) - 4, (cx << 4) + 19, (cz << 4) + 19));
					chunks.put(Town.key(cx, cz), chunk);
				}
			}
			Town world = new Town(chunks);
			long t0 = System.nanoTime();
			List<SetUps.SetUp> all = CaseVuote.cose(s, CityRepository.at(f.x(), f.z()), 36, x0, z0, 128);
			long took = (System.nanoTime() - t0) / 1_000_000;
			int up = 0, asked = 0;
			for (SetUps.SetUp one : all) {
				assertTrue(one.id().startsWith(SetUps.FAR), one.id());
				var blocks = one.blocks().get();
				if (blocks.isEmpty()) {
					continue;
				}
				asked++;
				var fit = one.fitting(world, m -> true);
				up += fit != null ? 1 : 0;
				if (fit == null) {
					blocks.forEach((at, b) -> System.out.println("  no " + one.id() + " " + at.toShortString() + " " + b.getBlock().getDescriptionId() + " su " + world.getBlockState(at.below()).getBlock().getDescriptionId() + ", c'è "
							+ world.getBlockState(at).getBlock().getDescriptionId()));
				}
				if (fit != null) {
					boards += (int) fit.values().stream().filter(b -> b.toString().contains("cartello_casa")).count();
					planks += fit.values().stream().anyMatch(b -> b.toString().contains("assi_porta")) ? 1 : 0;
					assertFalse(fit.values().stream().anyMatch(b -> b.toString().contains("acqua")), "nothing else");
				}
			}
			System.out.printf("%s: %d case chiuse da vedere, %d con qualcosa da appendere, %d riuscite, %d ms%n", town, all.size(), asked, up, took);
			assertTrue(up >= asked * 0.7, town + ": " + up + " of " + asked);
			houses += up;
		}
		assertTrue(houses > 30 && boards > 5 && planks > 3, houses + " houses, " + boards + " boards, " + planks + " doors with planks");
		assertEquals(0, CaseVuote.cose(s, CityRepository.get(), 36, 0, 256, 128).size(), "nothing of this in the city");
	}
}
