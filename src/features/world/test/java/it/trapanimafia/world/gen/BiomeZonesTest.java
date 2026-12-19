package it.trapanimafia.world.gen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.gen.BiomeZones.Zone;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The biomes of the city (TF-18, TF-22) on the real dataset: the colour of the water where one knows it, and their files. */
class BiomeZonesTest {
	private static CityData data;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = BiomeZonesTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
	}

	private static Zone zone(int x, int z) {
		return BiomeZones.cell(data, Math.floorDiv(x, 4), Math.floorDiv(z, 4));
	}

	@Test
	void everyWaterHasItsColour() {
		assertEquals(Zone.CITTA, zone(0, 0), "the middle of the city");
		assertEquals(Zone.PORTO, zone(-100, 650), "the harbour");
		assertEquals(Zone.PORTO, zone(400, 600), "the harbour before the shipyards");
		assertEquals(Zone.MARE_APERTO, zone(-1750, 1000), "outside the mole of the Colombaia");
		assertEquals(Zone.ERICE, zone(6700, -1800), "Erice");
		int shallow = 0, deep = 0;
		for (int x = -1500; x < 3000; x += 40) {
			for (int z = -3000; z < 0; z += 40) {
				Zone found = zone(x, z);
				shallow += found == Zone.MARE_BASSO ? 1 : 0;
				deep += found == Zone.MARE_APERTO ? 1 : 0;
				assertTrue(found != Zone.PORTO, "no harbour on the northern coast");
			}
		}
		assertTrue(shallow > 50 && deep > 200, "the sands of San Giuliano and the sea beyond: " + shallow + ", " + deep);
	}

	/** The middle of every basin has the colour of its brine. */
	@Test
	void theBasinsHaveTheColourOfTheirBrine() {
		int basins = 0, right = 0;
		Set<Zone> seen = new HashSet<>();
		for (SaltPans.Pan p : SaltPans.of(data).all()) {
			double[] m = p.shape().centroid();
			int x = (int) Math.floor(m[0] / 10), z = (int) Math.floor(m[1] / 10);
			if (p.whole() || p.kind() == SaltPans.Basin.DRY || !p.shape().containsBlock(x, z)) {
				continue;
			}
			basins++;
			Zone found = zone(x, z), wanted = p.kind() == SaltPans.Basin.EVAPORATION ? Zone.FREDDA : p.kind() == SaltPans.Basin.CONCENTRATION ? Zone.ROSA : Zone.BIANCA;
			right += found == wanted ? 1 : 0;
			seen.add(found);
		}
		assertTrue(right > basins * 0.95, right + " basins of " + basins);
		assertTrue(seen.containsAll(Set.of(Zone.FREDDA, Zone.ROSA, Zone.BIANCA)), "seen: " + seen);
	}

	/** What the game does when a world opens: it reads the nine biomes, then the source that puts them in their places. */
	@Test
	void theGameReadsTheBiomesAndTheirSource() throws Exception {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
		net.minecraft.core.HolderLookup.Provider vanilla = net.minecraft.data.registries.VanillaRegistries.createWorldLookup();
		var ops = vanilla.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
		var biomes = new net.minecraft.core.MappedRegistry<net.minecraft.world.level.biome.Biome>(net.minecraft.core.registries.Registries.BIOME, com.mojang.serialization.Lifecycle.stable());
		for (Zone zone : Zone.values()) {
			JsonObject json = JsonParser.parseString(Files.readString(Path.of("src/features/world/main/resources/data/trapani_mafia/worldgen/biome/" + zone.id + ".json"))).getAsJsonObject();
			var biome = net.minecraft.world.level.biome.Biome.DIRECT_CODEC.parse(ops, json).getOrThrow(m -> new AssertionError(zone + ": " + m));
			assertEquals(json.getAsJsonObject("effects").get("water_color").getAsString(), String.format("#%06x", biome.getWaterColor() & 0xFFFFFF), zone + ": its water");
			biomes.register(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, it.trapanimafia.core.TrapaniIds.id(zone.id)), biome,
					net.minecraft.core.RegistrationInfo.BUILT_IN);
		}
		net.minecraft.core.HolderGetter.Provider ours = new net.minecraft.core.HolderGetter.Provider() {
			@Override
			@SuppressWarnings("unchecked")
			public <T> java.util.Optional<? extends net.minecraft.core.HolderGetter<T>> lookup(net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<? extends T>> key) {
				return key.equals(net.minecraft.core.registries.Registries.BIOME) ? java.util.Optional.of((net.minecraft.core.HolderGetter<T>) (Object) biomes.freeze())
						: vanilla.lookup(key);
			}
		};
		var source = TrapaniBiomeSource.CODEC.codec().parse(net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, ours), new JsonObject())
				.getOrThrow(m -> new AssertionError("the source: " + m));
		assertEquals(Zone.values().length, source.possibleBiomes().size(), "the biomes of the dimension");
		// the same place at every height, and again after another one
		var resolver = source.createResolver(null);
		for (int[] at : new int[][] {{-25, 160, 1}, {1675, -450, 0}, {-25, 160, 1}, {0, 0, 2}, {-17, 160, 1}}) {
			String wanted = at[2] == 1 ? "porto" : at[2] == 0 ? "erice" : "trapani";
			for (int y : new int[] {-16, 16, 200}) {
				assertTrue(resolver.getNoiseBiome(at[0], y, at[1]).is(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
						it.trapanimafia.core.TrapaniIds.id(wanted))), wanted + " at height " + y);
			}
		}
	}

	@Test
	void everyZoneHasItsBiomeWithoutAnimals() throws Exception {
		Path dir = Path.of("src/features/world/main/resources/data/trapani_mafia/worldgen/biome");
		Set<String> waters = new HashSet<>();
		for (Zone zone : Zone.values()) {
			JsonObject biome = JsonParser.parseString(Files.readString(dir.resolve(zone.id + ".json"))).getAsJsonObject();
			waters.add(biome.getAsJsonObject("effects").get("water_color").getAsString());
			JsonObject spawns = biome.getAsJsonObject("attributes").getAsJsonObject("minecraft:gameplay/natural_mob_spawns").getAsJsonObject("argument").getAsJsonObject("spawns_by_category");
			spawns.entrySet().forEach(e -> assertTrue(e.getValue().getAsJsonArray().isEmpty(), zone + ": " + e.getKey()));
			// the rain of the game turns to snow under 0.15, and a block over the sea takes 0.00125 away
			double top = zone == Zone.ERICE ? 830 : 330;
			assertTrue(biome.get("temperature").getAsDouble() - (top - 72) * 0.00125 > 0.15, zone + " would have snow in July");
		}
		assertEquals(Zone.values().length - 1, waters.size(), "a colour each, Erice the one of the city");
		JsonObject dimension = JsonParser.parseString(Files.readString(Path.of("src/features/world/main/resources/data/trapani_mafia/dimension/trapani.json"))).getAsJsonObject();
		assertEquals("trapani_mafia:trapani", dimension.getAsJsonObject("generator").getAsJsonObject("biome_source").get("type").getAsString());
	}
}
