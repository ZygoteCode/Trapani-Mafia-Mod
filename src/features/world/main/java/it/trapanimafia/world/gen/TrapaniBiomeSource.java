package it.trapanimafia.world.gen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.BiomeZones.Zone;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.NoiseBiomeResolver;

import java.util.List;
import java.util.stream.Stream;

/**
 * The biomes of the city from the data ({@link BiomeZones}), the same at every height. The worlds made before it have it
 * too, in the chunks they have not generated yet; those they have keep the single biome saved in them.
 */
public final class TrapaniBiomeSource extends BiomeSource {
	public static final MapCodec<TrapaniBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			RegistryOps.<Biome, TrapaniBiomeSource>retrieveElement(key(Zone.CITTA)), RegistryOps.<Biome, TrapaniBiomeSource>retrieveElement(key(Zone.MARE_BASSO)),
			RegistryOps.<Biome, TrapaniBiomeSource>retrieveElement(key(Zone.MARE)), RegistryOps.<Biome, TrapaniBiomeSource>retrieveElement(key(Zone.MARE_APERTO)),
			RegistryOps.<Biome, TrapaniBiomeSource>retrieveElement(key(Zone.PORTO)), RegistryOps.<Biome, TrapaniBiomeSource>retrieveElement(key(Zone.FREDDA)),
			RegistryOps.<Biome, TrapaniBiomeSource>retrieveElement(key(Zone.ROSA)), RegistryOps.<Biome, TrapaniBiomeSource>retrieveElement(key(Zone.BIANCA)),
			RegistryOps.<Biome, TrapaniBiomeSource>retrieveElement(key(Zone.ERICE))
	).apply(i, i.stable((a, b, c, d, e, f, g, h, k) -> new TrapaniBiomeSource(List.of(a, b, c, d, e, f, g, h, k)))));

	/** The cells the answers of a resolver are kept for: a chunk asks the same sixteen at every height. */
	private static final int KEPT = 64;

	/** In the order of {@link Zone}. */
	private final List<? extends Holder<Biome>> biomes;

	private TrapaniBiomeSource(List<? extends Holder<Biome>> biomes) {
		this.biomes = biomes;
	}

	private static ResourceKey<Biome> key(Zone zone) {
		return ResourceKey.create(Registries.BIOME, TrapaniIds.id(zone.id));
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return biomes.stream().map(b -> b);
	}

	private record Kept(int x, int z, Holder<Biome> biome) {
	}

	@Override
	public NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
		// no lock: an answer lost between two threads is only asked again
		Kept[] kept = new Kept[KEPT];
		return (x, y, z) -> {
			int slot = (x & 7) << 3 | z & 7;
			Kept k = kept[slot];
			if (k == null || k.x() != x || k.z() != z) {
				CityRepository.Loaded city = CityRepository.at(x * 4 + 2, z * 4 + 2);
				Zone zone = city == null ? BiomeZones.wild(x * 4 + 2, z * 4 + 2) : BiomeZones.cell(city.data(), x, z);
				k = new Kept(x, z, biomes.get(zone.ordinal()));
				kept[slot] = k;
			}
			return k.biome();
		};
	}
}
