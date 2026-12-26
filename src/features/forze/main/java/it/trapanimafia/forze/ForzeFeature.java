package it.trapanimafia.forze;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * The armed forces as a town lives with them, the civil service, and the help of both to who needs it (phase 28): barracks heard from outside, ceremonies, families, work, floods and fires. There is no war in it, no enemy and nobody to
 * shoot at. The last of the features.
 */
public final class ForzeFeature implements ModInitializer {
	@Override
	public void onInitialize() {
		ForzeSuoni.register();
		OpzioniCaserma.register();
		InCaserma.register();
		LiberaUscita.register();
		Indotto.register();
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				if (level.getGameTime() % 10 == 7) {
					Ingresso.tick(level);
					long clock = level.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
					double hour = CityCalendar.hour(clock);
					InCaserma.suoni(level, day, hour);
					if (level.getGameTime() % 20 == 17 && Sistema.ZONE.acceso()) {
						InCaserma.gente(level, day, hour);
					}
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Ingresso.clear();
			Organico.clear();
			InCaserma.clear();
			LiberaUscita.clear();
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("forze").requires(TrapaniCommands.ADMIN).executes(c -> {
			for (Sistema s : Sistema.values()) {
				boolean on = s.acceso(), written = s.scritto(TrapaniConfig.get().forces);
				c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.forze.stato." + (on ? "acceso" : written ? "scuola" : "spento"), Component.translatable(s.key())).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY), false);
			}
			return 1;
		}).then(Commands.argument("sistema", StringArgumentType.word()).suggests((c, b) -> {
			for (Sistema s : Sistema.values()) {
				b.suggest(s.id());
			}
			return b.suggest("scuola").buildFuture();
		}).then(Commands.argument("acceso", BoolArgumentType.bool()).executes(c -> {
			String id = StringArgumentType.getString(c, "sistema");
			boolean on = BoolArgumentType.getBool(c, "acceso");
			Sistema s = Sistema.di(id);
			if (s == null && !id.equals("scuola")) {
				c.getSource().sendFailure(Component.translatable("trapani_mafia.forze.stato.nessuno", id));
				return 0;
			}
			if (s == null) {
				TrapaniConfig.get().forces.schoolMode = on;
			} else {
				s.scrivi(TrapaniConfig.get().forces, on);
			}
			TrapaniConfig.salva();
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.forze.stato." + (on ? "acceso" : "spento"), Component.translatable(s == null ? "trapani_mafia.forze.sistema.scuola" : s.key())), true);
			return 1;
		})))));
	}
}
