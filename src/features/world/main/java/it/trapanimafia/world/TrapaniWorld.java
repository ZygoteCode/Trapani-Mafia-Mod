package it.trapanimafia.world;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.gen.TrapaniChunkGenerator;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Set;

/**
 * World feature: the {@code trapani_mafia:trapani} dimension, its generator, travel in and out of the city.
 */
public final class TrapaniWorld implements ModInitializer {
	public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, TrapaniIds.id("trapani"));

	/** Where a player entered the city from; used by {@code /trapani esci}. Survives death. */
	public static final AttachmentType<GlobalPos> RETURN_POSITION = AttachmentRegistry.create(TrapaniIds.id("return_position"),
			builder -> builder.persistent(GlobalPos.CODEC).copyOnDeath());

	/** Set the first time a player enters the city (drives the welcome flow: phone, role choice). */
	public static final AttachmentType<Boolean> VISITED = AttachmentRegistry.create(TrapaniIds.id("visited"),
			builder -> builder.persistent(com.mojang.serialization.Codec.BOOL).copyOnDeath());

	/** Default arrival: the middle of Corso Vittorio Emanuele, the main street of the historic centre. */
	public static final String ARRIVAL_STREET = "Corso Vittorio Emanuele";

	@Override
	public void onInitialize() {
		it.trapanimafia.core.Prossimita.inCity = TrapaniWorld::isInCity;
		Materiali.register();
		Verde.register();
		Colture.register();
		TerrainEra.register();
		Rifinitura.register();
		Altezze.register();
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, TrapaniIds.id("city"), TrapaniChunkGenerator.CODEC);
		Registry.register(BuiltInRegistries.BIOME_SOURCE, TrapaniIds.id("trapani"), it.trapanimafia.world.gen.TrapaniBiomeSource.CODEC);
		TrapaniCommands.contribute(WorldCommands::register);
		CityServer.register();
		Preparativi.register();
		it.trapanimafia.world.live.TownLife.register();
		it.trapanimafia.world.live.CalendarSync.register();
		it.trapanimafia.world.live.MuriVeri.register();
		it.trapanimafia.core.Era.DOPO.add(p -> { // the ground may have come up over their head
			if (p.level().dimension() == LEVEL && !Approdo.libero(p.level(), p.blockPosition())) {
				net.minecraft.core.BlockPos at = Approdo.vicino(p.level(), new net.minecraft.core.BlockPos(p.getBlockX(), CityTerrain.standY(p.getBlockX(), p.getBlockZ()), p.getBlockZ()), 12);
				if (at != null) {
					p.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
				}
			}
		});
		it.trapanimafia.world.live.mare.Sbarco.register();
		it.trapanimafia.world.guide.Portami.register();
		it.trapanimafia.world.live.SetUps.init();
		it.trapanimafia.world.live.Lavagnette.register();
		it.trapanimafia.world.live.Restituiti.init();
		it.trapanimafia.world.live.Campetti.init();
		it.trapanimafia.world.live.Fairs.register();
		it.trapanimafia.world.live.Fresco.register();
		it.trapanimafia.world.live.Perline.register();
		it.trapanimafia.world.live.Kiosks.register();
		it.trapanimafia.world.live.Crates.register();
		it.trapanimafia.world.live.SaltYear.register();
		it.trapanimafia.world.live.Mastelli.register();
		it.trapanimafia.world.live.Lidi.register();
		it.trapanimafia.world.live.RoadWorks.register();
		it.trapanimafia.world.live.SensiAlternati.register();
		it.trapanimafia.world.live.Concert.register();
		it.trapanimafia.world.live.Opening.register();
		// Load the dataset off the critical path as soon as a server starts.
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			Thread loader = new Thread(TrapaniWorld::load, "trapani-city-loader");
			loader.setDaemon(true);
			loader.start();
			preparing = loader;
		});
		// the first steps of the world would ask for the same things: better a moment more behind the picture that says «one moment» than a town that starts by jerks
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Thread loader = preparing;
			preparing = null;
			if (loader != null) {
				try {
					loader.join(8_000);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
			}
		});
		TrapaniMafiaMod.LOGGER.info("Dimensione Trapani registrata");
	}

	private static volatile Thread preparing;

	/** The city, and what the first day would otherwise work out on the server thread: the stalls, the places of the events, the streets. */
	private static void load() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return;
		}
		try {
			it.trapanimafia.world.live.Fair.all().forEach(it.trapanimafia.world.live.Fair::stalls);
			it.trapanimafia.world.guide.Scene.all().forEach(it.trapanimafia.world.guide.Scene::spot);
			it.trapanimafia.world.live.RoadWorks.middle();
			it.trapanimafia.world.live.Opening.place();
			it.trapanimafia.world.route.StreetGraph.of(city.data(), city.index());
			for (String language : new String[] {it.trapanimafia.core.ModLang.ITALIAN, it.trapanimafia.core.ModLang.ENGLISH, it.trapanimafia.core.ModLang.SICILIAN}) {
				it.trapanimafia.core.ModLang.table(language);
			}
			Beaches.of(city.data());
			Livellamento.of(city.data());
			it.trapanimafia.world.gen.Abitato.of(city.data());
			Viali.of(city.data());
			it.trapanimafia.world.gen.Cave.at(city.data(), 0, 0);
			it.trapanimafia.world.gen.FishMarket.of(city.data());
			CityExits.cached(city.data());
			it.trapanimafia.world.gen.VillaMargherita.of(city.data());
			it.trapanimafia.world.gen.VillaMargherita.pepoli(city.data());
			it.trapanimafia.world.signals.StreetThings.of(city.data(), city.index());
			it.trapanimafia.world.gen.Camposanto.of(city.data(), city.index());
			it.trapanimafia.world.live.treno.Ferrovia.railY(0);
			WallWalk walls = WallWalk.of(city.data());
			if (walls != null) {
				walls.prepara();
			}
			Preparativi.prepara(city);
		} catch (RuntimeException e) {
			TrapaniMafiaMod.LOGGER.error("Preparazione della città non riuscita", e);
		}
	}

	public static ServerLevel level(MinecraftServer server) {
		return server.getLevel(LEVEL);
	}

	public static boolean isInCity(ServerPlayer player) {
		return player.level().dimension() == LEVEL;
	}

	/** Teleports a player into the city at the given block column, remembering where they came from: as soon as the place is there ({@link Arrivo}). */
	public static boolean enter(ServerPlayer player, int x, int z, float yaw) {
		return enter(player, x, z, () -> yaw);
	}

	/** The same, when which way one will look is known only once the place is there. */
	public static boolean enter(ServerPlayer player, int x, int z, java.util.function.Supplier<Float> yaw) {
		ServerLevel city = level(player.level().getServer());
		if (city == null) {
			return false;
		}
		if (!isInCity(player)) {
			player.setAttached(RETURN_POSITION, GlobalPos.of(player.level().dimension(), player.blockPosition()));
		}
		Arrivo.quando(player, city, x + 0.5, z + 0.5, p -> scende(p, city, x, z, yaw.get()));
		return true;
	}

	private static void scende(ServerPlayer player, ServerLevel city, int x, int z, float yaw) {
		double y = it.trapanimafia.world.CityTerrain.standY(x, z), px = x + 0.5, pz = z + 0.5;
		city.getChunk(x >> 4, z >> 4);
		BlockPos feet = BlockPos.containing(px, y + 0.01, pz);
		if (!Approdo.libero(city, feet)) { // the map does not know what has been put there since
			BlockPos near = Approdo.vicino(city, feet, 6);
			if (near != null) {
				px = near.getX() + 0.5;
				y = near.getY();
				pz = near.getZ() + 0.5;
			}
		}
		if (player.teleportTo(city, px, y, pz, Set.of(), yaw, 0f, true)) {
			TerrainEra.warn(player);
		}
	}

	/** Sends the player back to where they entered from (or the world spawn). */
	public static boolean leave(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		GlobalPos back = player.getAttached(RETURN_POSITION);
		ServerLevel target = back == null ? null : server.getLevel(back.dimension());
		BlockPos pos;
		if (target == null || target.dimension() == LEVEL) {
			target = server.overworld();
			pos = target.getRespawnData().pos();
		} else {
			pos = back.pos();
		}
		player.removeAttached(RETURN_POSITION);
		target.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
		BlockPos dry = Approdo.vicino(target, pos, 6);
		if (dry == null) { // a lake, a wall, nothing under the feet: from the beginning
			target = server.overworld();
			pos = target.getRespawnData().pos();
			target.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
			dry = Approdo.vicino(target, pos, 8);
		}
		pos = dry == null ? pos : dry;
		return player.teleportTo(target, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), player.getYRot(), 0f, true);
	}
}
