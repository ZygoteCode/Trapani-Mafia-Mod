package it.trapanimafia.world;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniScheduler;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelData;

import java.util.UUID;
import java.util.function.Function;

/**
 * A dedicated server whose world is Trapani (NC-14), when its owner asks for it in the configuration: the point where players are born is
 * in the city, a new one finds themselves before the door of their parents' house, whoever dies comes back there, and nobody but the
 * administrators leaves for the other worlds. The overworld is still there, empty: the clock and what the mod saves live in it. In
 * single player nothing changes, one enters with {@code /trapani entra}.
 */
public final class CityServer {
	/** Where the world was born before Trapani took its place, to give it back when the option is switched off. */
	private static final AttachmentType<GlobalPos> BEFORE = AttachmentRegistry.create(TrapaniIds.id("spawn_before"), b -> b.persistent(GlobalPos.CODEC));
	/** The door of somebody's home in the city, {x, z}, or null: the families say it. */
	private static volatile Function<UUID, int[]> homes = player -> null;

	private CityServer() {
	}

	/** Who knows where a player's family lives. */
	public static void homes(Function<UUID, int[]> door) {
		homes = door;
	}

	/** Whether the city is the only world of this server. */
	public static boolean on(MinecraftServer server) {
		return server != null && server.isDedicatedServer() && TrapaniConfig.get().server.trapaniIsTheWorld;
	}

	static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(CityServer::settle);
		ServerPlayerEvents.JOIN.register(player -> {
			MinecraftServer server = player.level().getServer();
			if (on(server)) {
				UUID id = player.getUUID();
				TrapaniScheduler.later(2, s -> {
					ServerPlayer p = s.getPlayerList().getPlayer(id);
					if (p != null && (!TrapaniWorld.isInCity(p) && !admin(p) || !Boolean.TRUE.equals(p.getAttached(TrapaniWorld.VISITED)))) {
						welcome(p);
					}
				});
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> {
			// who has a bed of their own wakes up there, the others at home
			if (!alive && on(player.level().getServer()) && player.getRespawnConfig() == null) {
				toHome(player);
			}
		});
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> {
			if (to.dimension() != TrapaniWorld.LEVEL && on(to.getServer()) && !admin(player)) {
				UUID id = player.getUUID();
				TrapaniScheduler.later(1, s -> {
					ServerPlayer p = s.getPlayerList().getPlayer(id);
					if (p != null && !TrapaniWorld.isInCity(p)) {
						toHome(p);
						p.sendSystemMessage(Component.translatable("trapani_mafia.world.only_trapani").withStyle(ChatFormatting.GRAY));
					}
				});
			}
		});
	}

	private static boolean admin(ServerPlayer p) {
		return TrapaniCommands.ADMIN.test(p.createCommandSourceStack());
	}

	/** Puts the point of birth in the city, or back where it was. */
	private static void settle(MinecraftServer server) {
		LevelData.RespawnData now = server.getRespawnData();
		boolean inCity = now.dimension().equals(TrapaniWorld.LEVEL);
		if (on(server)) {
			CityRepository.Loaded city = CityRepository.get();
			if (TrapaniWorld.level(server) == null || city == null) {
				TrapaniMafiaMod.LOGGER.error("Trapani non può fare da mondo principale: dimensione o dati della città assenti");
				return;
			}
			if (!inCity) {
				server.overworld().setAttached(BEFORE, now.globalPos());
				int[] at = city.streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
				int x = at == null ? 0 : at[0], z = at == null ? 0 : at[1];
				server.setRespawnData(LevelData.RespawnData.of(TrapaniWorld.LEVEL, new BlockPos(x, CityTerrain.standY(x, z), z), 90f, 0f));
				TrapaniMafiaMod.LOGGER.info("Trapani è il mondo principale del server: si nasce a {}, {}", x, z);
			}
		} else if (inCity) {
			GlobalPos before = server.overworld().getAttached(BEFORE);
			if (before != null) {
				server.setRespawnData(LevelData.RespawnData.of(before.dimension(), before.pos(), 0f, 0f));
				server.overworld().removeAttached(BEFORE);
				TrapaniMafiaMod.LOGGER.info("Trapani non è più il mondo principale: si nasce di nuovo dove si nasceva prima");
			}
		}
	}

	/** The street before the door of somebody's family, {x, z}, and the Corso for who has none. */
	static int[] home(CityRepository.Loaded city, UUID player) {
		int[] door = homes.apply(player);
		if (door != null) {
			int[] out = CityTerrain.doorSide(city.data(), city.index(), door[0], door[1]);
			return out != null ? out : door;
		}
		int[] street = city.streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
		return street == null ? new int[] {0, 0} : street;
	}

	private static boolean toHome(ServerPlayer p) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return false;
		}
		int[] at = home(city, p.getUUID());
		boolean there = TrapaniWorld.enter(p, at[0], at[1], 90f);
		p.removeAttached(TrapaniWorld.RETURN_POSITION); // there is nowhere to go back to
		return there;
	}

	/** The first time: before the door of home, with the telephone, the choice of who one is, and the mother who writes. */
	private static void welcome(ServerPlayer p) {
		if (!toHome(p)) {
			return;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.world.welcome").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		boolean first = !Boolean.TRUE.equals(p.getAttached(TrapaniWorld.VISITED));
		if (first) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.world.home").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
		}
		p.setAttached(TrapaniWorld.VISITED, true);
		TrapaniEvents.CITY_ENTERED.invoker().onEntered(p, first);
	}
}
