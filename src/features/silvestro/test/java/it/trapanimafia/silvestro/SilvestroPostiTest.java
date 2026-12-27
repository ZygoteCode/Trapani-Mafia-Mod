package it.trapanimafia.silvestro;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.arredi.Town;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** On the ground as the generator builds it, with its trees, its lamps and its walls (phase 31): everything of those days finds its room, and nothing stands on anything else. */
class SilvestroPostiTest {
	@BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
	}

	/** Where something would stand, or null where it finds no room. */
	private static Map<BlockPos, BlockState> posto(SetUp s) throws Exception {
		CityRepository.Loaded l = CityRepository.over(s.x() - 80, s.z() - 80, s.x() + 80, s.z() + 80);
		Town town = new Town(Map.of());
		for (int k = -1; k < s.others().size(); k++) {
			Map<BlockPos, BlockState> blocks = k < 0 ? s.blocks().get() : s.others().get(k).get();
			if (!blocks.isEmpty() && town.ciSta(l, blocks)) {
				return blocks;
			}
		}
		return null;
	}

	/** A stage in each of the eight squares, with nobody's trunk before who looks at it in Trapani. */
	@Test
	void theStages() throws Exception {
		for (Piazza p : Piazza.TUTTE) {
			int[] middle = p.scelta() != null ? p.scelta() : Piazze.centro(p.comune());
			CityRepository.at(middle[0], middle[1]);
			int[] at = Palchi.luogo(p);
			assertNotNull(at, p.comune());
			SetUp stage = SilvestroCose.di(27, at[0] - 4, at[1] - 4, at[0] + 5, at[1] + 5).stream().filter(s -> s.id().equals(Palchi.palco(p.comune()))).findFirst().orElse(null);
			assertNotNull(stage, p.comune() + " has no stage at " + at[0] + ", " + at[1]);
			Map<BlockPos, BlockState> blocks = posto(stage);
			assertNotNull(blocks, p.comune() + ": no room for the stage");
			long boards = blocks.values().stream().filter(b -> b.toString().contains("palco_pedana")).count();
			BlockPos first = blocks.keySet().iterator().next();
			System.out.println(p.comune() + ": " + boards + " boards at " + first.toShortString());
			assertTrue(boards >= 20 && blocks.values().stream().anyMatch(b -> b.toString().contains("schermo_conto")), p.comune());
			assertTrue(blocks.get(first).toString().contains("palco_pedana"), "the first one says where it stands");
		}
	}

	/** Everything else round the old town and in San Pietro, on the three days. */
	@Test
	void theRest() throws Exception {
		CityRepository.get();
		int all = 0, up = 0;
		Set<String> kinds = new HashSet<>();
		StringBuilder none = new StringBuilder();
		for (long day : new long[] {26, 27, 28}) {
			for (int[] box : new int[][] {{250, -200, 420, -40}, {-40, 210, 160, 370}, {240, -345, 320, -270}}) {
				List<SetUp> here = SilvestroCose.di(day, box[0], box[1], box[2], box[3]);
				Set<Long> taken = new HashSet<>();
				for (SetUp s : here) {
					if (s.id().contains("palco/")) {
						continue;
					}
					all++;
					Map<BlockPos, BlockState> blocks = posto(s);
					if (blocks == null) {
						none.append(' ').append(day).append(':').append(s.id());
						continue;
					}
					up++;
					kinds.add(s.id().replaceAll("[-0-9_]+$", "").replaceAll("^~", ""));
					if (!s.id().contains("resti/")) {
						for (BlockPos at : blocks.keySet()) {
							assertTrue(taken.add(at.asLong()), s.id() + " stands on something else");
						}
					}
				}
			}
		}
		System.out.println("set-ups: " + up + " of " + all + " " + kinds + "; without room:" + none);
		assertTrue(up > all * 0.9 && all > 60, up + " of " + all);
	}

	/** The notice of the mayor by the door of the town hall, in each town that has an ordinance. */
	@Test
	void theNotices() throws Exception {
		for (String town : List.of("trapani", "petrosino", "partanna")) {
			int[] m = Piazze.centro(town);
			CityRepository.at(m[0], m[1]);
			SetUp notice = SilvestroCose.di(27, m[0] - 960, m[1] - 960, m[0] + 960, m[1] + 960).stream().filter(s -> s.id().endsWith("avviso/" + town)).findFirst().orElse(null);
			assertNotNull(notice, town);
			assertNotNull(posto(notice), town + ": no room for it at " + notice.x() + ", " + notice.z());
			System.out.println("notice of " + town + " at " + notice.x() + ", " + notice.z());
		}
	}
}
