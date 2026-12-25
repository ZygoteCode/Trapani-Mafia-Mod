package it.trapanimafia.events.client;

import it.trapanimafia.arredi.AccendibileBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.TeleDrepano;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.client.StagioniClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/** What the televisions that are on show (phase 16 [NC3-130]): the picture of the programme of the hour, drawn in the place of the plain lit screen on each one's computer. */
final class Canali {
	private static String on = "";

	private Canali() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.player == null || mc.level.dimension() != TrapaniWorld.LEVEL) {
				if (!on.isEmpty()) {
					on = "";
					StagioniClient.alPosto(Map.of());
				}
				return;
			}
			if (mc.level.getGameTime() % 20 != 4) {
				return;
			}
			long clock = mc.level.getOverworldClockTime();
			String now = TeleDrepano.canale(TeleDrepano.adesso(CityCalendar.day(clock), CityCalendar.hour(clock)));
			if (!now.equals(on)) {
				on = now;
				StagioniClient.alPosto(di(now));
			}
		});
	}

	/** Each lit television, whichever way it looks, and what is drawn in its place. */
	static Map<BlockState, BlockState> di(String channel) {
		Map<BlockState, BlockState> out = new HashMap<>();
		for (String tv : new String[] {"televisore", "tv_tubo"}) {
			Block plain = BuiltInRegistries.BLOCK.getValue(TrapaniIds.id(tv)), shown = BuiltInRegistries.BLOCK.getValue(TrapaniIds.id(tv + "_canale_" + channel));
			for (BlockState s : plain.getStateDefinition().getPossibleStates()) {
				if (s.getValue(AccendibileBlock.LIT)) {
					out.put(s, shown.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, s.getValue(HorizontalDirectionalBlock.FACING)));
				}
			}
		}
		return out;
	}
}
