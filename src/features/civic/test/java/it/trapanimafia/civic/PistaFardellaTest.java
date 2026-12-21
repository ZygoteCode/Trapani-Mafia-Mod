package it.trapanimafia.civic;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.signals.Righe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cycle lane painted on the streets that are already there (phase 19 [UL-46]): the same city as if it had been built with it, and back. */
class PistaFardellaTest {
	private static PalettedContainerFactory containers;
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		containers = GameBlocks.containers();
		city = CityRepository.get();
	}

	@AfterEach
	void without() {
		Righe.cycle = false;
	}

	private static ProtoChunk built(int cx, int cz, boolean lane) {
		Righe.cycle = lane;
		ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
		CityChunkBuilder.build(chunk, city);
		return chunk;
	}

	/** How many blocks of the streets differ between two chunks. */
	private static int differ(ProtoChunk a, ProtoChunk b, int cx, int cz) {
		int n = 0;
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int x = cx << 4; x < (cx << 4) + 16; x++) {
			for (int z = cz << 4; z < (cz << 4) + 16; z++) {
				for (int y = 58; y < 84; y++) {
					n += a.getBlockState(p.set(x, y, z)) == b.getBlockState(p) ? 0 : 1;
				}
			}
		}
		return n;
	}

	@Test
	void theSameCityAsIfItHadBeenBuiltWithIt() {
		long[] chunks = PistaFardella.chunks(city.data());
		assertTrue(chunks.length > 100, "chunks of the avenue: " + chunks.length);
		int looked = 0, red = 0, bikes = 0, left = 0, back = 0;
		for (int k = 0; k < chunks.length; k += 9) {
			int cx = (int) (chunks[k] >> 32), cz = (int) chunks[k];
			ProtoChunk plain = built(cx, cz, false), before = built(cx, cz, false), lane = built(cx, cz, true);
			looked++;
			PistaFardella.lay(city, cx, cz, true, plain::getBlockState, (pos, state) -> plain.setBlockState(pos, state));
			left += differ(plain, lane, cx, cz);
			BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
			for (int x = cx << 4; x < (cx << 4) + 16; x++) {
				for (int z = cz << 4; z < (cz << 4) + 16; z++) {
					for (int y = 58; y < 84; y++) {
						BlockState s = plain.getBlockState(p.set(x, y, z));
						red += s.is(Materiali.PISTA_CICLABILE) ? 1 : 0;
						bikes += s.is(Materiali.SIMBOLO_BICI) ? 1 : 0;
					}
				}
			}
			PistaFardella.lay(city, cx, cz, false, plain::getBlockState, (pos, state) -> plain.setBlockState(pos, state));
			back += differ(plain, before, cx, cz);
		}
		System.out.printf("pista di via Fardella: %d chunk guardati, %d pezzi rossi, %d biciclette, %d blocchi diversi, %d al ritorno%n", looked, red, bikes, left, back);
		assertTrue(red > looked * 5 && bikes >= 3, "the lane is there: " + red + " pieces, " + bikes + " bicycles in " + looked + " chunks");
		assertEquals(0, left, "blocks that differ from the city built with the lane");
		assertEquals(0, back, "blocks that differ from the city as it was");
	}

	@Test
	void paintedInTheNightAfterTheVote() {
		Set<PianoTraffico.Misura> plan = EnumSet.of(PianoTraffico.Misura.CICLABILE, PianoTraffico.Misura.NAVETTA);
		assertFalse(PianoComune.painted(plan, 40, 40, 19), "not at once");
		assertFalse(PianoComune.painted(plan, 40, 41, 1), "not before the crew comes");
		assertTrue(PianoComune.painted(plan, 40, 41, 2.5) && PianoComune.painted(plan, 40, 42, 0.5), "from two in the night on");
		assertFalse(PianoComune.painted(EnumSet.of(PianoTraffico.Misura.NAVETTA), 40, 60, 12), "only when the plan wants it");
	}
}
