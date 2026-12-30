package it.trapanimafia.residents;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.UUID;

/**
 * Residents feature: the persistent census, the routine simulation and the visible citizens.
 */
public final class ResidentsFeature implements ModInitializer {
	public static final EntityType<CittadinoEntity> CITTADINO = register("cittadino",
			EntityType.Builder.<CittadinoEntity>of(CittadinoEntity::new, MobCategory.MISC)
					.noLootTable().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	/**
	 * The invisible seat of a citizen sitting on a bench, never summoned by commands. Not {@code noSave}: the game
	 * refuses to let anyone ride an entity whose type cannot be saved; the seat itself refuses to be saved instead.
	 */
	public static final EntityType<it.trapanimafia.residents.entity.SeatEntity> SEAT = register("seat",
			EntityType.Builder.<it.trapanimafia.residents.entity.SeatEntity>of(it.trapanimafia.residents.entity.SeatEntity::new, MobCategory.MISC)
					.noLootTable().sized(0.05f, 0.05f).noSummon().clientTrackingRange(10));

	/** The census lives on the overworld so that it exists even before anyone enters the city. */
	public static final AttachmentType<Census> CENSUS = AttachmentRegistry.create(TrapaniIds.id("census"),
			builder -> builder.persistent(Census.CODEC));

	/** Whom the players know in the towns of the province ({@link it.trapanimafia.residents.sim.Paesani}): by the person, by the player. Their people are made again, this is saved. */
	public static final AttachmentType<java.util.Map<String, java.util.Map<String, Resident.Relation>>> LEGAMI = AttachmentRegistry.create(TrapaniIds.id("paesani_legami"),
			b -> b.persistent(com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING, com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING, Resident.Relation.CODEC))));

	private static volatile Census census;
	private static volatile MinecraftServer server;
	private static final PopulationDirector DIRECTOR = new PopulationDirector();

	private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	@Override
	public void onInitialize() {
		FabricDefaultAttributeRegistry.register(CITTADINO, CittadinoEntity.attributes());
		ServerLifecycleEvents.SERVER_STARTED.register(ResidentsFeature::prepara);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			DIRECTOR.clear();
			markDirty();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			census = null;
			server = null;
		});
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				DIRECTOR.tick(level, census);
			}
		});
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(it.trapanimafia.residents.sim.Seating::click);
		TrapaniCommands.contribute(ResidentCommands::register);
		it.trapanimafia.world.live.TownLife.tenants(it.trapanimafia.residents.sim.Households::awake);
		it.trapanimafia.residents.sim.Programme.register();
		it.trapanimafia.residents.sim.Visitors.register();
		it.trapanimafia.residents.sim.Paesani.register();
	}

	/** The citizens, and what is known of them written aside before the first saving. */
	private static void prepara(MinecraftServer s) {
		loadOrGenerate(s);
		Census c = census;
		if (c != null) {
			java.util.List<Resident> all = java.util.List.copyOf(c.residents());
			net.minecraft.util.Util.backgroundExecutor().execute(() -> it.trapanimafia.residents.model.Compatto.prepara(all));
		}
	}

	private static void loadOrGenerate(MinecraftServer s) {
		server = s;
		Census saved = s.overworld().getAttached(CENSUS);
		CityRepository.Loaded city = CityRepository.get();
		if (saved != null && saved.size() > 0) {
			Census right = it.trapanimafia.residents.gen.Ruoli.settle(saved, city == null ? null : city.data());
			census = right;
			if (right != saved) {
				s.overworld().setAttached(CENSUS, right);
			}
			TrapaniMafiaMod.LOGGER.info("Censimento caricato: {} residenti (versione {}, era {})", right.size(), right.version(), saved.version());
			return;
		}
		if (city == null) {
			TrapaniMafiaMod.LOGGER.error("Dati città assenti: impossibile generare il censimento");
			return;
		}
		long t0 = System.nanoTime();
		Census generated = CensusGenerator.generate(city.data(), PlaceBook.get(), s.overworld().getSeed(),
				TrapaniConfig.get().population.virtualResidents);
		census = generated;
		s.overworld().setAttached(CENSUS, generated);
		TrapaniMafiaMod.LOGGER.info("Censimento generato in {} ms: {} residenti", (System.nanoTime() - t0) / 1_000_000, generated.size());
	}

	public static Census census() {
		return census;
	}

	/** Somebody of the census, one of those who are visiting today (Visitors), or of the towns of the province (Paesani). */
	public static Resident resident(UUID id) {
		Census c = census;
		Resident r = c == null ? null : c.get(id);
		r = r != null ? r : it.trapanimafia.residents.sim.Visitors.get(id);
		return r != null ? r : it.trapanimafia.residents.sim.Paesani.get(id);
	}

	/** Who has a part in the story ({@link it.trapanimafia.residents.gen.Ruoli}), or null. */
	public static Resident role(String name) {
		Census c = census;
		return c == null ? null : c.role(name);
	}

	/** Whether that is who commands the Carabinieri of the Compagnia. */
	public static boolean maresciallo(Resident r) {
		return r != null && r == role(it.trapanimafia.residents.gen.Ruoli.MARESCIALLO);
	}

	public static PopulationDirector director() {
		return DIRECTOR;
	}

	/** Marks the census as changed so it is written with the next world save. */
	public static void markDirty() {
		MinecraftServer s = server;
		Census c = census;
		if (s != null && c != null) {
			s.overworld().setAttached(CENSUS, c);
		}
	}
}
