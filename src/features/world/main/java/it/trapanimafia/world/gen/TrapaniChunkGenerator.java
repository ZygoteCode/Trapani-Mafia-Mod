package it.trapanimafia.world.gen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Chunk generator of the {@code trapani_mafia:trapani} dimension: the real city of Trapani, and the rest of its province around it, rebuilt at
 * 1 m = 1 block from OpenStreetMap data. Generation is progressive by nature (chunks are generated on
 * demand around players and saved once), so player builds are never overwritten; an old chunk is brought up to
 * date only by {@link it.trapanimafia.world.Rifinitura}, where nobody has touched it.
 */
public final class TrapaniChunkGenerator extends ChunkGenerator {
	public static final MapCodec<TrapaniChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
	).apply(instance, TrapaniChunkGenerator::new));

	public TrapaniChunkGenerator(BiomeSource biomeSource) {
		super(biomeSource);
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState random,
													   StructureManager structures, WorldGenRegion region,
													   Set<Holder<Biome>> biomes) {
		long t0 = System.nanoTime();
		int x = chunk.getPos().getMinBlockX(), z = chunk.getPos().getMinBlockZ();
		CityRepository.Loaded city = CityRepository.over(x - CityChunkBuilder.MARGIN, z - CityChunkBuilder.MARGIN, x + 15 + CityChunkBuilder.MARGIN, z + 15 + CityChunkBuilder.MARGIN);
		CityRepository.intera();
		CityChunkBuilder.build(chunk, city);
		it.trapanimafia.world.Rifinitura.nuovo(chunk);
		GenerationStats.record(System.nanoTime() - t0);
		return CompletableFuture.completedFuture(chunk);
	}

	@Override
	public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
		// The city is fully built by buildTerrain: no vanilla features (ores, lakes, flowers).
	}

	@Override
	public void spawnOriginalMobs(WorldGenRegion region) {
		// no animals loose in the city; the fishing boats moored in the harbour and the parrots in the aviaries of the Villa
		// are added with their chunk
		HarbourBoats.spawn(region);
		VillaBirds.spawn(region);
	}

	@Override
	public int getGenDepth() {
		// as tall as the dimension (dimension_type/trapani.json): the real terrain reaches Erice at about Y 825
		return 960;
	}

	@Override
	public int getSeaLevel() {
		return TrapaniGrid.SEA_SURFACE_Y + 1;
	}

	@Override
	public int getMinY() {
		return -64;
	}

	@Override
	public int getSpawnHeight(LevelHeightAccessor level) {
		return it.trapanimafia.world.CityTerrain.standY(0, 0);
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
		int minY = level.getMinY();
		NoiseColumn column = new NoiseColumn(minY, level.getHeight());
		CityRepository.Loaded city = CityRepository.at(x, z);
		boolean land = city != null ? it.trapanimafia.world.CityTerrain.land(city, x, z) : CityChunkBuilder.wild(x, z);
		// the real terrain (CityTerrain): the ground of the land, the sea bed under the water
		it.trapanimafia.world.TerrainModel terrain = it.trapanimafia.world.TerrainModel.get();
		double h = terrain == null ? Double.NaN : terrain.heightAt(x + 0.5, z + 0.5);
		int bed = Double.isNaN(h) ? TrapaniGrid.SEA_BED_Y
				: Math.max(minY + 2, Math.min(TrapaniGrid.SEA_SURFACE_Y - 2, TrapaniGrid.SEA_SURFACE_Y + (int) Math.round(h)));
		int top = !land ? bed : city == null ? it.trapanimafia.world.CityTerrain.terrainY(x, z) : it.trapanimafia.world.StreetLevels.at(city.data(), city.index(), x, z, true);
		for (int y = minY; y <= top; y++) {
			column.setSolid(y - minY);
		}
		if (!land) {
			for (int y = bed + 1; y <= TrapaniGrid.SEA_SURFACE_Y; y++) {
				column.setFluid(y - minY, Blocks.WATER.defaultBlockState());
			}
		}
		return column;
	}

	@Override
	public void addDebugScreenInfo(BiConsumer<String, String> out, RandomState random, BlockPos pos, SamplerContext context) {
		double[] ll = TrapaniGrid.toLatLon(pos.getX() + 0.5, pos.getZ() + 0.5);
		out.accept("Trapani", String.format(Locale.ROOT, "lat %.6f lon %.6f", ll[0], ll[1]));
	}
}
