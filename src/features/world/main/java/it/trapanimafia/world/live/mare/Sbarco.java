package it.trapanimafia.world.live.mare;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Colture;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.Porti;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

/** Who is aboard a trawler when it is about to leave is told, and then finds themselves on the quay (phase 20 [PV-22]). Server thread. */
public final class Sbarco {
	/** How long before one is told, in ticks. */
	private static final int AVVISO = 300;

	private Sbarco() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 9) {
				for (ServerPlayer p : level.players()) {
					if (!p.isSpectator() && level.getBlockState(p.blockPosition().below()).is(Colture.PONTE_NAVE)) {
						aboard(level, p);
					}
				}
			}
		});
	}

	private static void aboard(ServerLevel level, ServerPlayer p) {
		Uscite.Barca b = Uscite.sopra(p.getBlockX(), p.getBlockZ());
		double clock = level.getOverworldClockTime(), left = b == null ? Double.NaN : Uscite.parte(b, CityCalendar.day((long) clock)) - clock;
		if (left > AVVISO - 20 && left <= AVVISO) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.peschereccio.si_parte").withStyle(ChatFormatting.YELLOW));
		} else if (left > -20 && left <= 20) {
			double off = Porti.HALF_WIDE + 2.7;
			int x = (int) Math.floor(b.molo().x() - b.molo().nx() * off), z = (int) Math.floor(b.molo().z() - b.molo().nz() * off);
			p.teleportTo(level, x + 0.5, CityTerrain.streetY(x, z) + 1, z + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
			p.sendSystemMessage(Component.translatable("trapani_mafia.peschereccio.a_terra").withStyle(ChatFormatting.GRAY));
		}
	}
}
