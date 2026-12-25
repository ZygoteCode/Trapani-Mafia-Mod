package it.trapanimafia.world;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.world.Rifinitura.Esito;
import it.trapanimafia.world.city.CityFeatures.Building;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An old chunk of the old town brought to the city of today: what nobody has touched, and nothing else [NC-7, NC-8, NC3-349]. */
class RifinituraTest {
	private static final int CX = -28, CZ = 14, MIN = -64;
	private static PalettedContainerFactory containers;

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
	}

	private static ProtoChunk chunk() {
		return Rifinitura.rifatto(new ChunkPos(CX, CZ), LevelHeightAccessor.create(MIN, 960), containers);
	}

	private static int[] case_() {
		int[] house = new int[256];
		Arrays.fill(house, -1);
		CityRepository.Loaded data = CityRepository.at(CX * 16 + 8, CZ * 16 + 8);
		for (int b : data.index().buildings(CX * 16, CZ * 16, CX * 16 + 15, CZ * 16 + 15)) {
			Building q = data.data().buildings().get(b);
			for (int c = 0; c < 256; c++) {
				if (q.shape().containsBlock(CX * 16 + (c & 15), CZ * 16 + (c >> 4))) {
					house[c] = b;
				}
			}
		}
		return house;
	}

	private static int[] terra() {
		int[] y = new int[256];
		for (int c = 0; c < 256; c++) {
			y[c] = CityTerrain.groundY(CX * 16 + (c & 15), CZ * 16 + (c >> 4));
		}
		return y;
	}

	private static Esito confronta(ProtoChunk now, ProtoChunk fresh, List<Long> marks, Map<Integer, Map<Integer, BlockState>> hands, int[] house) {
		return Rifinitura.confronta(now.getSections(), fresh.getSections(), marks, hands, house, terra(), Set.of(), CX * 16, MIN, CZ * 16);
	}

	@Test
	void onlyWhatNobodyHasTouched() {
		ProtoChunk world = chunk(), today = chunk();
		long t0 = System.nanoTime();
		for (int k = 0; k < 20; k++) {
			Rifinitura.impronte(world);
		}
		System.out.printf("  i segni di un pezzo del centro: %.2f ms%n", (System.nanoTime() - t0) / 20e6);
		List<Long> marks = Rifinitura.impronte(world);
		assertEquals(marks, Rifinitura.impronte(today), "the same generator leaves the same marks");
		int[] house = case_(), ground = terra();
		assertEquals(0, confronta(world, today, marks, Map.of(), house).cambi().size(), "nothing to do");

		// the generator of tomorrow: another stone on the ground of the street, another over the head of a building
		int street = -1, roof = -1, other = -1;
		for (int c = 0; c < 256; c++) {
			if (house[c] < 0) {
				street = c;
			} else if (roof < 0) {
				roof = c;
			} else if (house[c] != house[roof]) {
				other = c;
			}
		}
		assertTrue(street >= 0 && roof >= 0, "a street and a building");
		int ys = ground[street] + 9, yr = ground[roof] + 3;
		mette(today, street, ys, Blocks.GOLD_BLOCK.defaultBlockState());
		mette(today, roof, yr, Blocks.GOLD_BLOCK.defaultBlockState());
		Esito all = confronta(world, today, marks, Map.of(), house);
		assertEquals(2, all.cambi().size(), "both go ahead: " + all.cambi());
		assertEquals(0, all.toccate());

		// a player has put a block in that house and it is written down: the house stays as it is, the street goes ahead
		int yp = ground[roof] + 2;
		BlockState was = legge(world, roof, yp);
		mette(world, roof, yp, Blocks.DIAMOND_BLOCK.defaultBlockState());
		Map<Integer, Map<Integer, BlockState>> hands = new HashMap<>();
		hands.computeIfAbsent(yp - MIN >> 4, k -> new HashMap<>()).put((yp - MIN & 15) << 8 | roof, was);
		Set<Integer> shut = new HashSet<>(List.of(house[roof]));
		Esito mine = Rifinitura.confronta(world.getSections(), today.getSections(), marks, hands, house, ground, shut, CX * 16, MIN, CZ * 16);
		assertEquals(1, mine.cambi().size(), "only the street: " + mine.cambi());
		assertEquals(0, mine.toccate(), "the marks hold, but for the hands");

		// something has changed and nobody has written it down: the section does not go ahead, nor does the house
		Esito unknown = confronta(world, today, marks, Map.of(), house);
		assertTrue(unknown.toccate() == 1 && unknown.edificiLasciati() >= 1 && unknown.cambi().stream().noneMatch(c -> c.y() == yr), unknown.toString());
	}

	@Test
	void aDoorIsTheSameOpenOrShut() {
		BlockState door = Blocks.OAK_DOOR.defaultBlockState();
		assertEquals(Rifinitura.segno(door), Rifinitura.segno(door.setValue(DoorBlock.OPEN, true)));
		assertNotEquals(Rifinitura.segno(door), Rifinitura.segno(door.setValue(DoorBlock.FACING, net.minecraft.core.Direction.EAST)));
		assertNotEquals(Rifinitura.segno(Blocks.STONE.defaultBlockState()), Rifinitura.segno(Blocks.DIRT.defaultBlockState()));
	}

	private static BlockState legge(ProtoChunk c, int column, int y) {
		return c.getSection(y - MIN >> 4).getBlockState(column & 15, y - MIN & 15, column >> 4);
	}

	private static void mette(ProtoChunk c, int column, int y, BlockState s) {
		LevelChunkSection q = c.getSection(y - MIN >> 4);
		q.setBlockState(column & 15, y - MIN & 15, column >> 4, s, false);
	}
}
