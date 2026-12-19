package it.trapanimafia.world;

import com.mojang.serialization.Codec;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.TrapaniIds;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Which city a world holds (TF-16). The cities generated before v0.11 stand on flat ground: their chunks stay as they
 * were saved, while the chunks generated now rise with the real terrain, so old and new districts do not meet. A world
 * remembers its era: {@link #FLAT} when the city was already on disk the first time the terrain came, {@link #TERRAIN}
 * when it is generated with it. Whoever enters a flat city is told to create a new world for the city on the terrain.
 */
public final class TerrainEra {
	public static final int FLAT = 1;
	public static final int TERRAIN = 2;

	static final AttachmentType<Integer> ERA = AttachmentRegistry.create(TrapaniIds.id("city_terrain"),
			b -> b.persistent(Codec.INT));

	private TerrainEra() {
	}

	static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(TerrainEra::settle);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (TrapaniWorld.isInCity(handler.player)) {
				warn(handler.player);
			}
		});
	}

	/** On the first start with the terrain: a city already saved is flat, otherwise it will be generated on the terrain. */
	static void settle(MinecraftServer server) {
		if (server.overworld().getAttached(ERA) != null) {
			return;
		}
		Path region = DimensionType.getStorageFolder(TrapaniWorld.LEVEL, server.getWorldPath(LevelResource.ROOT)).resolve("region");
		boolean saved;
		try (Stream<Path> files = Files.list(region)) {
			saved = files.anyMatch(p -> p.getFileName().toString().endsWith(".mca"));
		} catch (IOException e) {
			saved = false; // no folder: the city has never been generated in this world
		}
		server.overworld().setAttached(ERA, saved ? FLAT : TERRAIN);
		if (saved) {
			TrapaniMafiaMod.LOGGER.warn("La Trapani di questo mondo e' stata generata piatta, prima del rilievo: i quartieri nuovi non combaceranno");
		}
	}

	/** The era of the city of this world ({@link #TERRAIN} until the server has settled it). */
	public static int of(MinecraftServer server) {
		Integer era = server.overworld().getAttached(ERA);
		return era == null ? TERRAIN : era;
	}

	/** Told whenever a player enters a flat city, or joins the game inside it. */
	static void warn(ServerPlayer player) {
		if (of(player.level().getServer()) == FLAT) {
			player.sendSystemMessage(Component.translatable("trapani_mafia.world.flat_city").withStyle(ChatFormatting.GOLD));
		}
	}
}
