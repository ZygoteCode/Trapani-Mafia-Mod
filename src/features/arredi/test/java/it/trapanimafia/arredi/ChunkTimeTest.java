package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityChunkBuilder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

/**
 * How long a chunk of the city takes, without the game and on one thread: only when asked, with the environment variable
 * {@code TRAPANI_TEMPO} set to anything. The first pass warms the machine up and is not counted; each place is built as a player
 * finds it, its houses never seen before.
 */
class ChunkTimeTest {
	/** Places of sixteen by sixteen chunks, by their first block: to warm up, and to measure. */
	private static final int[][] WARM = {{1400, -700}, {3700, 4050}, {700, 100}}, PLACES = {{-600, 60}, {-200, 60}, {400, -300}, {2500, -700}, {6400, -2200}};

	@Test
	void aChunkInTime() throws Exception {
		Assumptions.assumeTrue(System.getenv("TRAPANI_TEMPO") != null, "TRAPANI_TEMPO is not set");
		PalettedContainerFactory containers = GameBlocks.containers();
		CityRepository.Loaded city = CityRepository.get();
		for (int[] at : WARM) {
			build(containers, city, at);
		}
		Profile profile = "profilo".equals(System.getenv("TRAPANI_TEMPO")) ? new Profile(Thread.currentThread()) : null;
		for (int[] at : PLACES) {
			double[] ms = build(containers, city, at);
			Arrays.sort(ms);
			System.out.printf(java.util.Locale.ROOT, "from %d,%d: %d chunks, %.2f ms on average, %.2f in the middle, %.1f for one in twenty, %.1f the slowest%n",
					at[0], at[1], ms.length, Arrays.stream(ms).average().orElse(0), ms[ms.length / 2], ms[ms.length * 19 / 20], ms[ms.length - 1]);
		}
		if (profile != null) {
			profile.print();
		}
	}

	/** Looks at what the thread is doing every two thousandths of a second, and counts: {@code TRAPANI_TEMPO=profilo}. */
	private static final class Profile extends Thread {
		private final Thread of;
		private final java.util.Map<String, Integer> inside = new java.util.HashMap<>(), at = new java.util.HashMap<>();

		Profile(Thread of) {
			this.of = of;
			setDaemon(true);
			start();
		}

		@Override
		public void run() {
			try {
				while (true) {
					Thread.sleep(2);
					java.util.Set<String> seen = new java.util.HashSet<>();
					boolean first = true;
					for (StackTraceElement f : of.getStackTrace()) {
						if (!f.getClassName().startsWith("it.trapanimafia.world")) {
							continue;
						}
						String name = f.getClassName().substring(f.getClassName().lastIndexOf('.') + 1) + "." + f.getMethodName();
						synchronized (this) {
							if (first) {
								at.merge(name + ":" + f.getLineNumber(), 1, Integer::sum);
							}
							if (seen.add(name)) {
								inside.merge(name, 1, Integer::sum);
							}
						}
						first = false;
					}
				}
			} catch (InterruptedException e) {
				// the measure is over
			}
		}

		synchronized void print() {
			interrupt();
			for (var map : java.util.List.of(inside, at)) {
				map.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(45).forEach(e -> System.out.println("from " + e.getValue() + " " + e.getKey()));
				System.out.println("from --");
			}
		}
	}

	private static double[] build(PalettedContainerFactory containers, CityRepository.Loaded city, int[] at) {
		double[] ms = new double[256];
		for (int k = 0; k < ms.length; k++) {
			ProtoChunk chunk = new ProtoChunk(new ChunkPos((at[0] >> 4) + k % 16, (at[1] >> 4) + k / 16), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
			long t = System.nanoTime();
			CityChunkBuilder.build(chunk, city);
			ms[k] = (System.nanoTime() - t) / 1e6;
		}
		return ms;
	}
}
