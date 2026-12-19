package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.gen.monument.Monument;
import it.trapanimafia.world.gen.monument.Voliere;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.List;

/**
 * The parrots of the aviaries of the Villa Margherita (TF-19), created with the chunk inside the cages, where they stay: one
 * on every other perch.
 */
public final class VillaBirds {
	private VillaBirds() {
	}

	/** Where the birds are let out: {x, z, the ground block of the cage}. Pure. */
	public static List<int[]> spots(CityData data, it.trapanimafia.world.CityIndex index) {
		List<int[]> out = new ArrayList<>();
		for (Monument m : Monument.all(data)) {
			if (m instanceof Voliere cages) {
				List<int[]> perches = cages.perches();
				for (int k = 0; k < perches.size(); k += 2) {
					out.add(new int[] {perches.get(k)[0], perches.get(k)[1], m.level(data, index)});
				}
			}
		}
		return out;
	}

	static void spawn(WorldGenRegion region) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return;
		}
		ChunkPos chunk = region.getCenter();
		for (int[] at : spots(city.data(), city.index())) {
			if (at[0] >> 4 != chunk.x() || at[1] >> 4 != chunk.z()) {
				continue;
			}
			Parrot bird = EntityTypes.PARROT.create(region.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
			if (bird == null) {
				continue;
			}
			bird.snapTo(at[0] + 0.5, at[2] + 1, at[1] + 0.5, CityHash.at(at[0], at[1], 77) % 360, 0f);
			bird.finalizeSpawn(region, region.getCurrentDifficultyAt(bird.blockPosition()), EntitySpawnReason.CHUNK_GENERATION, null);
			bird.setPersistenceRequired();
			region.addFreshEntityWithPassengers(bird);
		}
	}
}
