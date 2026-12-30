package it.trapanimafia.viaggi.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.viaggi.CabinaEntity;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.client.funivia.FuniviaRenderer;
import it.trapanimafia.world.live.funivia.Linea;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The cableway in the game: the platform of the lower station with its cabins, a ride up, the eyes closed on the way, the upper station. */
final class FuniviaAutotest {
	private static CabinaEntity cabin;
	private static double startY;

	private FuniviaAutotest() {
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				p.stopRiding();
				long day = CityCalendar.day(s.overworld().getOverworldClockTime());
				// not the day of the maintenance, nor those of the north-west wind, nor a Monday: then it opens after lunch
				while (it.trapanimafia.world.live.funivia.Funivia.shut(day) != null || it.trapanimafia.world.live.funivia.Funivia.hours(day)[0] > 10) {
					day++;
				}
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set " + (day * 24 + 5) * 1000); // eleven in the morning
				double[] at = Linea.column(5, Linea.HALF + 2.4);
				p.teleportTo(TrapaniWorld.level(s), at[0], Linea.VALLE_FLOOR, at[1], Set.of(), Linea.yawUp() + 90, 8f, true);
			});
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				cabin = p.level().getEntitiesOfClass(CabinaEntity.class, p.getBoundingBox().inflate(12)).stream().findFirst().orElse(null);
			});
			if ((cabin == null || FuniviaRenderer.drawn() < 4) && ctx.stepTicks < 400) {
				return false;
			}
			ctx.check(cabin != null, "a cabin one can get into at the platform of the lower station");
			ctx.check(FuniviaRenderer.drawn() >= 4, "cabins drawn on the line: " + FuniviaRenderer.drawn());
			ctx.screenshot("160-funivia-valle");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				if (cabin != null) {
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "give @s trapani_mafia:biglietto_funivia 2");
					cabin.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
				}
				startY = p.getY();
				ctx.check(p.getVehicle() instanceof CabinaEntity, "the player gets into the cabin with a ticket");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(420));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ctx.check(p.getVehicle() instanceof CabinaEntity && p.getY() > startY + 6, "the cabin climbs with the player in it: " + Math.round(p.getY() - startY) + " blocks up");
			});
			ctx.screenshot("161-funivia-in-cabina");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> player(s).stopRiding()); // the eyes closed: one wakes up at the top
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ctx.check(p.getY() > 700 && Math.hypot(p.getX() - Linea.MONTE_X, p.getZ() - Linea.MONTE_Z) < 20, "the player wakes up at the upper station: " + Math.round(p.getX()) + ", " + Math.round(p.getY()) + ", " + Math.round(p.getZ()));
			});
			ctx.screenshot("162-funivia-monte");
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
