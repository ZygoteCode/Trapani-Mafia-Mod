package it.trapanimafia.arredi;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What is solid is written in a list (phase 33). The game of 26.4 does not look at the shape of a block any more to know where the ground is and what stops the rain: it reads the tags
 * blocks_motion and blocks_motion_no_leaves. Ours were in none of them, and it rained into the houses; the coaches set one down inside a building, for on the streets there was no ground.
 * The lists are written from the blocks themselves: TRAPANI_SOLIDI=1 writes them again.
 */
class SolidiTest {
	private static final Path TAGS = Path.of("src", "features", "world", "main", "resources", "data", "minecraft", "tags", "block");

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** Our blocks that stop who walks, by the rule the game itself used to follow: a shape of some size, or a whole block high. */
	private static Set<String> solid(boolean leaves) {
		Set<String> out = new TreeSet<>();
		for (Block b : BuiltInRegistries.BLOCK) {
			String id = BuiltInRegistries.BLOCK.getKey(b).toString();
			if (id.startsWith("trapani_mafia:") && b instanceof LeavesBlock == leaves && b.getStateDefinition().getPossibleStates().stream().anyMatch(BlockState::isSolid)) {
				out.add(id);
			}
		}
		return out;
	}

	private static Set<String> written(String tag) throws Exception {
		Path file = TAGS.resolve(tag + ".json");
		return !Files.exists(file) ? Set.of() : JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("values").asList().stream().map(JsonElement::getAsString)
				.collect(Collectors.toCollection(TreeSet::new));
	}

	private static void write(String tag, Set<String> ids) throws Exception {
		Files.writeString(TAGS.resolve(tag + ".json"), "{\n\t\"values\": [\n" + ids.stream().map(i -> "\t\t\"" + i + "\"").collect(Collectors.joining(",\n")) + "\n\t]\n}\n");
	}

	@Test
	void whatIsSolidIsInTheListOfTheGame() throws Exception {
		Set<String> solid = solid(false), leaves = solid(true);
		System.out.println("solid blocks of ours: " + solid.size() + ", of leaves: " + leaves.size());
		if ("1".equals(System.getenv("TRAPANI_SOLIDI"))) {
			write("blocks_motion_no_leaves", solid);
			write("blocks_motion", leaves);
		}
		for (String must : List.of("basole", "asfalto", "marciapiede", "cordolo", "lastre_banchina", "cuneo", "rivestimento")) {
			assertTrue(solid.contains("trapani_mafia:" + must), must);
		}
		assertEquals(solid, written("blocks_motion_no_leaves"), "write the list again with TRAPANI_SOLIDI=1");
		assertEquals(leaves, written("blocks_motion"), "write the list again with TRAPANI_SOLIDI=1");
	}
}
