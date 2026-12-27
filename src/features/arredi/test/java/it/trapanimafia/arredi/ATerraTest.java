package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.live.ATerra;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where things are put down in the open, on the ground as the generator builds it (phase 32: the pumps, the bins, the signs of the cleaning that nobody had ever seen, because they were looked for a
 * block too low): near every filling station and before every front door there is a cell for something, and it is on the ground.
 */
class ATerraTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** How many cells about a point have room for something; each of them stands on something firm. */
	private static int liberi(Town town, int x, int z, int r) {
		int n = 0;
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				BlockPos at = ATerra.cella(town, x + dx, z + dz);
				if (at == null) {
					continue;
				}
				assertTrue(town.getBlockState(at).isAir() && town.getBlockState(at.above()).isAir());
				assertTrue(town.getBlockState(at.below()).isFaceSturdy(town, at.below(), Direction.UP), "in the air at " + at.toShortString());
				assertEquals(it.trapanimafia.world.CityTerrain.standY(at.getX(), at.getZ()), at.getY());
				n++;
			}
		}
		return n;
	}

	@Test
	void byThePumpsAndTheDoorsThereIsRoom() throws Exception {
		CityRepository.Loaded city = CityRepository.get();
		List<String> without = new ArrayList<>();
		List<int[]> stations = city.data().pois().stream().filter(p -> p.kind() == PoiKind.FUEL).limit(6).map(p -> new int[] {p.blockX(), p.blockZ()}).toList();
		assertTrue(stations.size() > 3, "filling stations: " + stations.size());
		StringBuilder said = new StringBuilder("A TERRA pumps");
		for (int[] s : stations) {
			int n = liberi(new Town(s[0] - 9, s[1] - 9, s[0] + 9, s[1] + 9), s[0], s[1], 9);
			said.append(' ').append(n);
			if (n < 24) {
				without.add("station " + s[0] + "," + s[1] + ": " + n);
			}
		}
		said.append(", doors");
		int doors = 0, step = Math.max(1, city.data().buildings().size() / 14);
		for (int b = step / 2; b < city.data().buildings().size() && doors < 12; b += step) {
			List<Lot> lots = city.data().buildings().get(b).lots();
			if (lots.isEmpty()) {
				continue;
			}
			Lot door = lots.getFirst();
			int n = liberi(new Town(door.doorX() - 4, door.doorZ() - 4, door.doorX() + 4, door.doorZ() + 4), door.doorX(), door.doorZ(), 4);
			said.append(' ').append(n);
			doors++;
			if (n < 3) {
				without.add("door " + door.doorX() + "," + door.doorZ() + ": " + n);
			}
		}
		System.out.println(said);
		assertTrue(without.size() <= 1, "no room on the ground: " + without);
	}
}
